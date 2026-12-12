"""仅准备一个密询平台验收账号；默认只读计划，root独立审查后才可执行。"""
from __future__ import annotations
import argparse
import hashlib
import json
import re
import secrets
import subprocess
from pathlib import Path
from urllib.parse import urlsplit
import bcrypt
from db_bridge import ROOT, MYSQL, platform_connection, mysql
from migrate_database import private_directory

USERNAME = 'mixun_uat_5d65'
ROLE_KEY = 'mixun_uat_5d65'
ROLE_NAME = '密询验收专用_5d65'
MENU_HASH = '2c999e5fe00703382aaaac4b9c2a0982056e3dfc4e5d47efd649aa1fc6b20be0'
MERGE_SQL_HASH = 'fc47eb291c34262b3bf7a56629e024e03be5f24d734856707cfc51f55430dc5c'
MANIFEST_HASH = 'e8c81566676520de41e9294003182f60e133c321660c72bafd02d901669ac7b1'
EVIDENCE = ROOT / '文档/项目/密询社交项目/证据'
PLAN = EVIDENCE / '后台验收账号准备计划.json'
REPORT = EVIDENCE / '后台验收账号.json'
DOCUMENT = ROOT / '文档/项目/密询社交项目/后台验收账号入口.md'
COORDINATOR = ROOT / '.runtime/mixun-verification/admin-uat-setup.json'
TABLE_KEYS = {'sys_user': ['user_id'], 'sys_role': ['role_id'],
              'sys_user_role': ['user_id', 'role_id'], 'sys_role_menu': ['role_id', 'menu_id'],
              'sys_menu': ['menu_id'], 'sys_role_dept': ['role_id', 'dept_id'],
              'sys_user_post': ['user_id', 'post_id']}
INSERT_COLUMNS = {
 'sys_user': {'user_name','nick_name','user_type','dept_id','password','status','del_flag',
              'email','phonenumber','create_by','create_time','pwd_update_date','remark'},
 'sys_role': {'role_name','role_key','role_sort','data_scope','menu_check_strictly',
              'dept_check_strictly','status','del_flag','create_by','create_time','remark'},
 'sys_user_role': {'user_id','role_id'}, 'sys_role_menu': {'role_id','menu_id'}}
MENU_QUERY = """WITH RECURSIVE scope AS (
 SELECT menu_id,parent_id,COALESCE(perms,'') perms,menu_type,COALESCE(component,'') component,
 COALESCE(path,'') path,status,visible FROM sys_menu WHERE parent_id=0 AND path='mixun'
 UNION ALL SELECT m.menu_id,m.parent_id,COALESCE(m.perms,''),m.menu_type,COALESCE(m.component,''),
 COALESCE(m.path,''),m.status,m.visible FROM sys_menu m JOIN scope s ON m.parent_id=s.menu_id)
 SELECT menu_id,parent_id,perms,menu_type,component,path,status,visible FROM scope ORDER BY menu_id;"""

def q(value: str) -> str:
    return "'" + str(value).replace('\\','\\\\').replace("'","\\'") + "'"

def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2)+'\n', encoding='utf8')

def validate_login_url(url):
    if not url:
        return None
    parsed = urlsplit(url)
    if (parsed.scheme not in ('http','https') or parsed.hostname not in ('localhost','127.0.0.1','::1')
            or parsed.username or parsed.password or parsed.query or '?' in parsed.fragment):
        raise RuntimeError('登录入口须为已核实的本机管理端URL，不得带凭据或查询参数')
    return url

def validate_schema(columns):
    for table, inserted in INSERT_COLUMNS.items():
        if not inserted.issubset(columns.get(table, {})):
            raise RuntimeError('平台表缺少已审插入字段：'+table)
        for column, info in columns[table].items():
            if info['nullable']=='NO' and info['default']=='<NULL>' and 'auto_increment' not in info['extra'] and column not in inserted:
                raise RuntimeError('平台表另有未赋值必填列：'+table+'.'+column)
    for table, column in [('sys_user','user_id'),('sys_role','role_id')]:
        if 'auto_increment' not in columns[table][column]['extra']:
            raise RuntimeError('新身份主键不是自增，停止')
    if columns['sys_user']['dept_id']['nullable']!='YES':
        raise RuntimeError('平台部门不允许NULL，须先确认合法部门，不能猜测')
    for table,column,size in [('sys_user','password',60),('sys_user','user_name',len(USERNAME)),
                              ('sys_role','role_name',len(ROLE_NAME)),('sys_role','role_key',len(ROLE_KEY))]:
        if columns[table][column]['type']!='varchar' or int(columns[table][column]['length'])<size:
            raise RuntimeError('平台字符字段容量不符合样本规则：'+table+'.'+column)

def validate_menus(rows, pages):
    if len(rows)!=122 or len({r['menu_id'] for r in rows})!=122:
        raise RuntimeError('密询菜单必须恰好122个不同ID')
    roots=[r for r in rows if r['parent_id']=='0']
    if len(roots)!=1 or roots[0]['path']!='mixun' or roots[0]['menu_type']!='M' or roots[0]['perms']:
        raise RuntimeError('密询根菜单不符合已审范围')
    root=roots[0]['menu_id'];expected_ids={root}
    if len(pages)!=32:
        raise RuntimeError('菜单来源清单不是32页')
    for page in pages:
        candidates=[r for r in rows if r['parent_id']==root and r['path']==page['resource']]
        if len(candidates)!=1:
            raise RuntimeError('密询子页不唯一或缺失')
        item=candidates[0]
        if item['menu_type']!='C' or item['component']!=page['component'] or item['perms']!=page['listPermission']:
            raise RuntimeError('密询子页路由/权限不同于已审清单')
        expected_ids.add(item['menu_id'])
        buttons=[r for r in rows if r['parent_id']==item['menu_id']]
        if len(buttons)!=len(page['buttons']) or {r['perms'] for r in buttons}!=set(page['buttons']) or any(r['menu_type']!='F' for r in buttons):
            raise RuntimeError('密询按钮权限不同于已审清单')
        expected_ids.update(r['menu_id'] for r in buttons)
    if expected_ids!={r['menu_id'] for r in rows} or any(r['status']!='0' or r['visible']!='0' for r in rows):
        raise RuntimeError('菜单包含额外对象、停用或隐藏项，须先复核')
    if any(r['perms'] and not re.fullmatch(r'mixun:[A-Za-z0-9_]+:[A-Za-z0-9_]+',r['perms']) for r in rows):
        raise RuntimeError('禁止通配符或其他项目/系统权限')
    scope={'target':{'host':'localhost','port':3306,'database':'ry-vue'},'userName':USERNAME,'roleKey':ROLE_KEY,'menus':rows}
    if sha(json.dumps(scope,sort_keys=True,separators=(',',':'),ensure_ascii=False).encode())!=MENU_HASH:
        raise RuntimeError('122个菜单ID/权限快照与已审版本不一致')

def capture_baseline(connection, columns, exclude=None):
    """仅把数据库内计算的行SHA带回进程，不取出原账号/密码等行内容。"""
    result={};exclude=exclude or {}
    for table,keys in TABLE_KEYS.items():
        names=list(columns[table])
        if not all(re.fullmatch(r'[A-Za-z0-9_]+',c) for c in names):
            raise RuntimeError('元数据字段标识不安全')
        where=exclude.get(table,'')
        sql='SELECT SHA2(CAST(JSON_ARRAY('+','.join('`'+c+'`' for c in names)+') AS CHAR),256) FROM `'+table+'`'+where+' ORDER BY '+','.join('`'+c+'`' for c in keys)+';'
        hashes=mysql(sql,connection=connection).splitlines()
        if any(not re.fullmatch(r'[0-9a-fA-F]{64}',h) for h in hashes):
            raise RuntimeError('旧行摘要响应异常，停止；不输出正文')
        result[table]={'count':len(hashes),'sha256':sha('\n'.join(hashes).encode())}
    return result

def inspect_target(connection):
    config,_=connection
    if (config['host'],config['port'],config['database'])!=('localhost',3306,'ry-vue'):
        raise RuntimeError('只接受本次明确的localhost:3306/ry-vue')
    names=','.join(q(t) for t in TABLE_KEYS)
    engines=mysql('SELECT table_name,engine FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('+names+');',connection=connection).splitlines()
    if len(engines)!=len(TABLE_KEYS) or any(r.split('\t')[1]!='InnoDB' for r in engines):
        raise RuntimeError('平台相关表未全部确认InnoDB')
    triggers=mysql("SELECT COUNT(*) FROM information_schema.triggers WHERE trigger_schema=DATABASE() AND event_object_table IN ('sys_user','sys_role','sys_user_role','sys_role_menu');",connection=connection).strip()
    if triggers!='0':
        raise RuntimeError('写入表存在触发器，不能保证不修改旧账号/权限')
    cols=mysql('SELECT table_name,column_name,data_type,is_nullable,COALESCE(column_default,\'<NULL>\'),extra,COALESCE(character_maximum_length,0) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name IN ('+names+') ORDER BY table_name,ordinal_position;',connection=connection)
    columns={t:{} for t in TABLE_KEYS}
    for line in cols.splitlines():
        table,column,kind,nullable,default,extra,length=line.split('\t')
        columns[table][column]={'type':kind,'nullable':nullable,'default':default,'extra':extra,'length':length}
    validate_schema(columns)
    index_rows=mysql("SELECT table_name,index_name,non_unique,GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name IN ('sys_user','sys_role') GROUP BY table_name,index_name,non_unique;",connection=connection).splitlines()
    indexes=[line.split('\t') for line in index_rows]
    name_indexes={column:any(len(row)==4 and row[0]==table and row[2]=='0' and row[3]==column for row in indexes)
                  for table,column in [('sys_user','user_name'),('sys_role','role_key'),('sys_role','role_name')]}
    manifest=EVIDENCE/'菜单与页面映射.json'
    if sha(manifest.read_bytes())!=MANIFEST_HASH or sha((ROOT/'contracts/mixun/database/ruoyi-platform-merge.sql').read_bytes())!=MERGE_SQL_HASH:
        raise RuntimeError('菜单来源文件不是已审版本')
    pages=json.loads(manifest.read_text(encoding='utf8'))['pages']
    rows=[dict(zip(['menu_id','parent_id','perms','menu_type','component','path','status','visible'],r.split('\t'))) for r in mysql(MENU_QUERY,connection=connection).splitlines()]
    validate_menus(rows,pages)
    collision=mysql('SELECT COUNT(*) FROM sys_user WHERE user_name='+q(USERNAME)+'; SELECT COUNT(*) FROM sys_role WHERE role_key='+q(ROLE_KEY)+' OR role_name='+q(ROLE_NAME)+';',connection=connection).splitlines()
    if collision!=['0','0']:
        raise RuntimeError('同名账号或角色已存在，禁止覆盖、更新或复用')
    return {'columns':columns,'menus':rows,'pages':pages,'uniqueNameIndexes':name_indexes,'baseline':capture_baseline(connection,columns)}

def make_sql(menus, encoded):
    sql=["SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';",
         "SET @mixun_admin_lock=GET_LOCK('mixun:admin-uat:5d65',10);",
         'CREATE TEMPORARY TABLE mixun_admin_uat_guard(ok INT NOT NULL) ENGINE=InnoDB;',
         'SET TRANSACTION ISOLATION LEVEL REPEATABLE READ;', 'START TRANSACTION;']
    def guard(condition):sql.append('INSERT INTO mixun_admin_uat_guard(ok) SELECT IF(('+condition+'),1,NULL);')
    guard('@mixun_admin_lock=1')
    guard('NOT EXISTS(SELECT 1 FROM sys_user WHERE user_name='+q(USERNAME)+')')
    guard('NOT EXISTS(SELECT 1 FROM sys_role WHERE role_key='+q(ROLE_KEY)+' OR role_name='+q(ROLE_NAME)+')')
    # Snapshot pins every ID, parent, permission, route/component and visibility; no prefix grant.
    for row in menus:
        if not row['menu_id'].isdigit() or not row['parent_id'].isdigit():raise RuntimeError('菜单ID响应无效')
        sql.append('SELECT menu_id INTO @mixun_admin_menu_lock FROM sys_menu WHERE menu_id='+row['menu_id']+' FOR SHARE;')
        cond=['menu_id='+row['menu_id'],'parent_id='+row['parent_id']]
        for column in ['perms','menu_type','component','path','status','visible']:
            cond.append('BINARY COALESCE(`'+column+'`,\'\')=BINARY '+q(row[column]))
        guard('(SELECT COUNT(*) FROM sys_menu WHERE '+' AND '.join(cond)+')=1')
    sql += ["INSERT INTO sys_role(role_name,role_key,role_sort,data_scope,menu_check_strictly,dept_check_strictly,status,del_flag,create_by,create_time,remark) VALUES ("+q(ROLE_NAME)+','+q(ROLE_KEY)+",1000,'5',1,1,'0','0','mixun-uat-setup',NOW(),'仅密询122菜单的普通验收角色');",'SET @mixun_admin_role=LAST_INSERT_ID();']
    guard('@mixun_admin_role>1 AND NOT EXISTS(SELECT 1 FROM sys_role_menu WHERE role_id=@mixun_admin_role) AND NOT EXISTS(SELECT 1 FROM sys_user_role WHERE role_id=@mixun_admin_role) AND NOT EXISTS(SELECT 1 FROM sys_role_dept WHERE role_id=@mixun_admin_role)')
    sql += ["INSERT INTO sys_user(user_name,nick_name,user_type,dept_id,password,status,del_flag,email,phonenumber,create_by,create_time,pwd_update_date,remark) VALUES ("+q(USERNAME)+",'密询合成验收员','00',NULL,"+q(encoded)+",'0','0','','','mixun-uat-setup',NOW(),NOW(),'本地合成验收账号，不是真实人员');",'SET @mixun_admin_user=LAST_INSERT_ID();']
    guard('@mixun_admin_user>1 AND NOT EXISTS(SELECT 1 FROM sys_user_role WHERE user_id=@mixun_admin_user) AND NOT EXISTS(SELECT 1 FROM sys_user_post WHERE user_id=@mixun_admin_user)')
    sql.append('INSERT INTO sys_user_role(user_id,role_id) VALUES (@mixun_admin_user,@mixun_admin_role);')
    sql.append('INSERT INTO sys_role_menu(role_id,menu_id) VALUES '+','.join('(@mixun_admin_role,'+r['menu_id']+')' for r in menus)+';')
    guard('(SELECT COUNT(*) FROM sys_user_role WHERE user_id=@mixun_admin_user)=1')
    guard('(SELECT COUNT(*) FROM sys_role_menu WHERE role_id=@mixun_admin_role)=122')
    sql += ['COMMIT;','SELECT @mixun_admin_user,@mixun_admin_role;']
    return '\n'.join(sql)

def run_transaction(sql,connection):
    config,environment=connection
    result=subprocess.run([str(MYSQL),'--no-defaults','--batch','--raw','--skip-column-names',
        '--binary-mode','--skip-reconnect','--default-character-set=utf8mb4','--host',config['host'],
        '--port',str(config['port']),'--user',config['user'],'--database',config['database']],
        input=sql.encode(),capture_output=True,env=environment,timeout=120)
    if result.returncode:
        codes=[x.decode() for x in re.findall(rb'ERROR\s+(\d+)',result.stderr)]
        raise RuntimeError('新增账号事务失败，需核对结果；仅错误编号：'+','.join(codes))
    lines=result.stdout.decode('utf-8-sig').strip().splitlines()
    if len(lines)!=1 or not re.fullmatch(r'\d+\t\d+',lines[0]):
        raise RuntimeError('事务身份回读异常，须按私有pending记录核对，不重试')
    user_id,role_id=map(int,lines[0].split('\t'))
    if user_id<=1 or role_id<=1:raise RuntimeError('新增身份不是普通账号/角色')
    return user_id,role_id

def verify_created(connection,user_id,role_id,menus,encoded,pages):
    unique=mysql('SELECT COUNT(*) FROM sys_user WHERE user_name='+q(USERNAME)+'; SELECT COUNT(*) FROM sys_role WHERE role_key='+q(ROLE_KEY)+'; SELECT COUNT(*) FROM sys_role WHERE role_name='+q(ROLE_NAME)+';',connection=connection).splitlines()
    if unique!=['1','1','1']:
        raise RuntimeError('提交后同名账号/角色不唯一，不宣布成功，按新ID定向核对')
    current_menus=[dict(zip(['menu_id','parent_id','perms','menu_type','component','path','status','visible'],r.split('\t'))) for r in mysql(MENU_QUERY,connection=connection).splitlines()]
    validate_menus(current_menus,pages)
    row=mysql('SELECT u.user_name,u.user_type,IF(u.dept_id IS NULL,1,0),u.status,u.del_flag,IF(BINARY u.password=BINARY '+q(encoded)+',1,0),r.role_key,r.data_scope,r.status,r.del_flag,r.role_id FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.user_id JOIN sys_role r ON r.role_id=ur.role_id WHERE u.user_id='+str(user_id)+';',connection=connection).splitlines()
    if row!=['\t'.join([USERNAME,'00','1','0','0','1',ROLE_KEY,'5','0','0',str(role_id)])]:
        raise RuntimeError('新增用户/角色状态、密码快照或归属不符，停止')
    actual=mysql('SELECT role_id,menu_id FROM sys_role_menu WHERE role_id='+str(role_id)+' ORDER BY menu_id;',connection=connection).splitlines()
    if actual!=[str(role_id)+'\t'+r['menu_id'] for r in menus]:
        raise RuntimeError('新角色不是恰好原122菜单，不宣布成功')

def execute(context,connection,login_url):
    if not login_url:raise RuntimeError('执行前需--login-url提供已核实管理端入口，不猜端口')
    if COORDINATOR.exists() or REPORT.exists() or DOCUMENT.exists():
        raise RuntimeError('已有后台验收账号记录，禁止重复创建/重置，先按原记录核对')
    destination=private_directory();credential=destination/'凭据.md';state_file=destination/'execution.json'
    state={'status':'pending','userName':USERNAME,'roleKey':ROLE_KEY,'menuSnapshotSha256':MENU_HASH,
           'privateCredentialFile':credential.relative_to(ROOT).as_posix()}
    COORDINATOR.parent.mkdir(parents=True,exist_ok=True)
    with COORDINATOR.open('x',encoding='utf8') as stream:json.dump(state,stream,ensure_ascii=False)
    write_json(state_file,state)
    try:
        # 当前若依UserConstants限定5—20位；24字节会生成32字符而被登录前置校验拒绝。
        password=secrets.token_urlsafe(15)
        if not 5 <= len(password) <= 20: raise RuntimeError('测试密码不符合若依长度约束')
        encoded=bcrypt.hashpw(password.encode(),bcrypt.gensalt(rounds=10)).decode()
        credential.write_text('# 本机密询后台验收凭据\n\n仅当前操作者和SYSTEM可访问；不要复制到Git、聊天或截图。\n\n- 登录入口：'+login_url+'\n- 账号：`'+USERNAME+'`\n- 密码：`'+password+'`\n- 权限：普通平台账号，独立角色，仅密询122菜单；不是超级管理员。\n- 验证码与安全策略：保留平台原配置，通过正常登录界面操作。\n',encoding='utf8')
        state['status']='transaction-pending';write_json(state_file,state);write_json(COORDINATOR,state)
        user_id,role_id=run_transaction(make_sql(context['menus'],encoded),connection)
        state.update(status='committed-verifying',userId=user_id,roleId=role_id);write_json(state_file,state);write_json(COORDINATOR,state)
        verify_created(connection,user_id,role_id,context['menus'],encoded,context['pages'])
        exclude={'sys_user':' WHERE user_id<>'+str(user_id),'sys_role':' WHERE role_id<>'+str(role_id),
                 'sys_user_role':' WHERE user_id<>'+str(user_id),'sys_role_menu':' WHERE role_id<>'+str(role_id)}
        old_after=capture_baseline(connection,context['columns'],exclude)
        if old_after!=context['baseline']:raise RuntimeError('旧平台行摘要/计数变化，需独立核对；不自动恢复或改旧行')
        totals=capture_baseline(connection,context['columns'])
        deltas={'sys_user':1,'sys_role':1,'sys_user_role':1,'sys_role_menu':122,'sys_menu':0,'sys_role_dept':0,'sys_user_post':0}
        if any(totals[t]['count']!=context['baseline'][t]['count']+delta for t,delta in deltas.items()):
            raise RuntimeError('新增行数不符合唯一账号/角色范围，停止')
        report={'status':'已新增普通平台验收账号，尚未正常UI登录/业务验收','userName':USERNAME,'userId':user_id,'roleKey':ROLE_KEY,'roleId':role_id,
          'target':{k:connection[0][k] for k in ('host','port','database')},'loginUrl':login_url,
          'menuSnapshotSha256':MENU_HASH,'grantedMenus':context['menus'],'menuAssignments':122,
          'beforeCounts':{t:x['count'] for t,x in context['baseline'].items()},'afterCounts':{t:x['count'] for t,x in totals.items()},
          'oldRowDigestsBefore':context['baseline'],'oldRowDigestsAfter':old_after,'oldRowsUnchanged':True,
          'existingAccountUpdates':0,'existingPermissionUpdates':0,'newSuperAdmin':False,
          'privateCredentialFile':credential.relative_to(ROOT).as_posix(),'captchaOrSecuritySettingsChanged':False,'uniqueNameIndexes':context['uniqueNameIndexes']}
        write_json(REPORT,report)
        DOCUMENT.write_text('# 本机密询后台验收账号入口\n\n仅用于本机已批准验收；不是用户小程序会员账号。\n\n- 登录入口：['+login_url+']('+login_url+')\n- 账号：`'+USERNAME+'`\n- 密码：[查看访问受限的私有凭据](<'+credential.resolve().as_posix()+'>)。明文仅在该文件，不进入项目或Git。\n- 权限：独立普通角色，仅密询122菜单；无平台用户/角色管理及其他项目菜单授权。\n- 验证码、安全设置及登录流程不变；首次登录/安全提示按真实界面处理。\n- 验收只使用专用合成样本；含历史个人信息的列表先过滤/遮蔽，不公开真实个人内容。\n- 状态：账号已创建，尚未因此证明登录或业务通过。\n',encoding='utf8')
        state['status']='verified';write_json(state_file,state);write_json(COORDINATOR,state)
        print(json.dumps({k:report[k] for k in ['status','userName','userId','roleId','menuAssignments','oldRowsUnchanged']},ensure_ascii=False))
        return report
    except Exception as exc:
        state.update(status='failed-or-commit-unknown-verify-before-resume',errorClass=type(exc).__name__)
        write_json(state_file,state);write_json(COORDINATOR,state)
        raise RuntimeError('账号准备失败或提交待核；保留原私有记录，不重试、不输出凭据/SQL正文') from None

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute-reviewed-plan',action='store_true')
    parser.add_argument('--login-url',help='由root核实的本机管理端正常登录入口，不带凭据或参数')
    args=parser.parse_args();login_url=validate_login_url(args.login_url)
    if args.execute_reviewed_plan and COORDINATOR.exists():raise RuntimeError('已有pending/完成记录，禁止重复执行')
    connection=platform_connection();context=inspect_target(connection)
    plan={'status':'只读准备计划，未新建账号/角色/权限关系','target':{k:connection[0][k] for k in ('host','port','database')},
          'userName':USERNAME,'roleKey':ROLE_KEY,'roleName':ROLE_NAME,'dataScope':'5','deptId':None,
          'menuSnapshotSha256':MENU_HASH,'grantedMenus':context['menus'],'menuAssignments':122,
          'beforeCounts':{t:x['count'] for t,x in context['baseline'].items()},'beforeOldRowDigests':context['baseline'],
          'captchaOrSecuritySettingsChanged':False,'newSuperAdmin':False,'existingRowUpdates':0,'generatedCredentials':False,'uniqueNameIndexes':context['uniqueNameIndexes'],
          'concurrencyBoundary':'本工作流GET_LOCK、RR内菜单FOR SHARE、提交后同名各1及完整菜单快照；不新增schema唯一索引，不以事后counts替代并发保护。'}
    write_json(PLAN,plan)
    if args.execute_reviewed_plan:execute(context,connection,login_url)
    else:print(json.dumps({k:plan[k] for k in ['status','userName','roleKey','menuAssignments','menuSnapshotSha256','generatedCredentials']},ensure_ascii=False))

if __name__=='__main__':main()
