"""修复本次AI生成的超长测试密码；仅限定未登录的102号合成账号，默认只读。"""
import argparse
import bcrypt
import json
import re
import secrets
from db_bridge import ROOT, platform_connection, mysql


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'], config['port'], config['database']) != ('localhost', 3306, 'ry-vue'):
        raise RuntimeError('仅允许本次本机库')
    report_path = ROOT/'文档/项目/密询社交项目/证据/后台验收账号.json'
    report = json.loads(report_path.read_text(encoding='utf-8'))
    path = (ROOT/report['privateCredentialFile']).resolve()
    if not path.is_relative_to((ROOT/'.runtime/mixun-migration').resolve()):
        raise RuntimeError('私有凭据路径不符')
    text = path.read_text(encoding='utf-8')
    match = re.search(r'密码[：:]\s*`([^`\r\n]+)`', text)
    if not match: raise RuntimeError('凭据格式不符')
    old_password = match.group(1)
    rows = mysql("SELECT user_id,user_name,password,status,del_flag,create_by,IF(login_date IS NULL,1,0) FROM sys_user WHERE user_id=102 AND user_name='mixun_uat_5d65';", connection=connection).strip().splitlines()
    if len(rows) != 1: raise RuntimeError('测试账号不唯一')
    row = rows[0].split('\t')
    if row[:2] != ['102', 'mixun_uat_5d65'] or row[3:] != ['0','0','mixun-uat-setup','1']:
        raise RuntimeError('仅接受本次未登录合成账号，不操作其他账号')
    if not bcrypt.checkpw(old_password.encode(), row[2].encode()):
        raise RuntimeError('私有文件与数据库不匹配，停止')
    constants = (ROOT/'ruoyi-backend/ruoyi-common/src/main/java/com/ruoyi/common/constant/UserConstants.java').read_text(encoding='utf-8')
    minimum = int(re.search(r'PASSWORD_MIN_LENGTH\s*=\s*(\d+)', constants)[1])
    maximum = int(re.search(r'PASSWORD_MAX_LENGTH\s*=\s*(\d+)', constants)[1])
    if (minimum, maximum) != (5,20) or len(old_password) <= maximum:
        raise RuntimeError('不是本次已确认的超长密码缺陷，不执行修复')
    plan = {'userId':102,'userName':row[1],'oldLength':len(old_password),'newLength':20,
            'databaseHashMatchesPrivateFile':True,'scope':'仅修正本次生成的不可登录测试凭据，角色及菜单不变'}
    if not args.execute_reviewed_plan:
        print(json.dumps(plan,ensure_ascii=False)); return
    pending = path.with_name('credential-repair.json')
    if pending.exists(): raise RuntimeError('存在执行记录，须先核对，不盲重置')
    password = secrets.token_urlsafe(15)
    if len(password) != 20: raise RuntimeError('密码长度不符')
    encoded = bcrypt.hashpw(password.encode(),bcrypt.gensalt(rounds=10)).decode()
    # 提交结果未知时可从同一ACL私有目录恢复；成功后移除pending中的明文。
    state = dict(plan,status='pending',newPassword=password)
    with pending.open('x',encoding='utf-8') as stream: json.dump(state,stream,ensure_ascii=False)
    def quote(value): return "'"+value.replace('\\','\\\\').replace("'","\\'")+"'"
    sql = "START TRANSACTION; UPDATE sys_user SET password="+quote(encoded)+",pwd_update_date=NOW(),update_by='mixun-uat-repair',update_time=NOW() WHERE user_id=102 AND user_name='mixun_uat_5d65' AND create_by='mixun-uat-setup' AND status='0' AND del_flag='0' AND login_date IS NULL AND BINARY password=BINARY "+quote(row[2])+"; SELECT ROW_COUNT(); COMMIT;"
    changed = mysql(sql,connection=connection).strip()
    current = mysql("SELECT password FROM sys_user WHERE user_id=102 AND user_name='mixun_uat_5d65';",connection=connection).strip()
    if changed != '1' or not bcrypt.checkpw(password.encode(),current.encode()):
        raise RuntimeError('写入未确认；保留私有pending，停止登录')
    replacement = text[:match.start(1)] + password + text[match.end(1):]
    temporary = path.with_name('credential-repaired.pending')
    temporary.write_text(replacement,encoding='utf-8'); temporary.replace(path)
    stored = re.search(r'密码[：:]\s*`([^`\r\n]+)`',path.read_text(encoding='utf-8'))[1]
    if not bcrypt.checkpw(stored.encode(),current.encode()): raise RuntimeError('文件回读未确认')
    state.pop('newPassword'); state['status']='verified'
    pending.write_text(json.dumps(state,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    report['credentialCompatibilityRepair']=state
    report_path.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(state,ensure_ascii=False))


if __name__ == '__main__': main()
