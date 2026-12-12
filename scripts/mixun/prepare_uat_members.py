"""仅新增标记的本地业务验收会员；不创建若依管理员，不认证、不送余额、不改旧账号。"""
from __future__ import annotations
import argparse
import json
import secrets
import uuid
import bcrypt
from db_bridge import ROOT, platform_connection, mysql
from migrate_database import private_directory

COORDINATOR = ROOT / '.runtime/mixun-verification/uat-setup.json'
MEMBER_REFERENCE_COLUMNS = {'uid','from_uid','to_uid','related_uid','reported_uid','share_uid','target_uid','sender_uid','recipient_uid','user_id','follow_user_id','cancel_user_id'}


def literal(value):
    return "'" + value.replace('\\', '\\\\').replace("'", "\\'") + "'"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'], config['port'], config['database']) != ('localhost', 3306, 'ry-vue'):
        raise RuntimeError('只在已批准本机数据库准备合成样本')
    prefix = 'MXUAT_' + uuid.uuid4().hex[:10].upper()
    report = {'status': '计划：仅新增3个合成业务会员、未认证、资料关闭、全部余额为0',
              'target': {key: config[key] for key in ('host','port','database')}, 'samplePrefix': prefix,
              'existingAccountUpdates': 0, 'platformAccountOrRoleWrites': 0, 'certificationWrites': 0}
    if not args.execute_reviewed_plan:
        print(json.dumps(report, ensure_ascii=False))
        return
    if COORDINATOR.exists():
        raise RuntimeError('本次已有样本准备记录，禁止重复造人或重置；先按原私有记录核对')
    engines = mysql("SELECT engine FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('w_user','w_user_info','w_user_wallet_balance','w_user_privacy_settings','w_user_spouse_config');", connection=connection).splitlines()
    if len(engines) != 5 or any(engine != 'InnoDB' for engine in engines):
        raise RuntimeError('样本涉及5表未全部核实为事务引擎')
    reference_columns = []
    metadata = mysql('SELECT table_name,column_name,data_type FROM information_schema.columns WHERE table_schema=DATABASE();', connection=connection)
    for line in metadata.splitlines():
        table, column, kind = line.split('\t')
        if table.startswith(('w_', 'm_')) and column in MEMBER_REFERENCE_COLUMNS and kind in ('tinyint','smallint','mediumint','int','bigint') and (table,column) != ('w_user','uid'):
            if not all(part.replace('_','').isalnum() for part in (table,column)):
                raise RuntimeError('会员引用标识符未通过安全核对')
            reference_columns.append((table,column))
    if not reference_columns:
        raise RuntimeError('没有确认会员引用元数据，停止')
    destination = private_directory()
    members = {}
    sql = ["SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';",
           "SET @mixun_uat_lock=GET_LOCK('mixun:uat-members',10);",
           'CREATE TEMPORARY TABLE mixun_uat_guard(ok INT NOT NULL) ENGINE=InnoDB;',
           'START TRANSACTION;',
           'INSERT INTO mixun_uat_guard(ok) SELECT IF(@mixun_uat_lock=1,1,NULL);']
    for alias in ('A','B','C'):
        username = prefix + '_' + alias
        if mysql('SELECT COUNT(*) FROM w_user WHERE mixun_id=' + literal(username) + ';', connection=connection).strip() != '0':
            raise RuntimeError('样本标识已存在，不覆盖或重置')
        password = secrets.token_urlsafe(24)
        encoded = bcrypt.hashpw(password.encode(), bcrypt.gensalt(rounds=10)).decode()
        members[alias] = {'mixunId': username, 'password': password}
        nickname = '密询迁移验收' + alias
        reference_guard = ' AND '.join(f'NOT EXISTS(SELECT 1 FROM `{table}` WHERE `{column}`=@mixun_uat_uid_{alias})' for table,column in reference_columns)
        sql += [f"INSERT INTO mixun_uat_guard(ok) SELECT IF(NOT EXISTS(SELECT 1 FROM w_user WHERE mixun_id={literal(username)}),1,NULL);",
                f"INSERT INTO w_user(nickname,password,mixun_id,status,create_time) VALUES ({literal(nickname)},{literal(encoded)},{literal(username)},0,NOW());",
                f'SET @mixun_uat_uid_{alias}=LAST_INSERT_ID();',
                # 原库有孤儿；新主表自增ID不代表关联表从未用过该UID。命中就回滚，不接管旧资产/认证。
                f"INSERT INTO mixun_uat_guard(ok) SELECT IF(NOT EXISTS(SELECT 1 FROM w_user_info WHERE uid=@mixun_uat_uid_{alias}) AND NOT EXISTS(SELECT 1 FROM w_user_wallet_balance WHERE uid=@mixun_uat_uid_{alias}) AND NOT EXISTS(SELECT 1 FROM w_user_privacy_settings WHERE uid=@mixun_uat_uid_{alias}) AND NOT EXISTS(SELECT 1 FROM w_user_spouse_config WHERE uid=@mixun_uat_uid_{alias}) AND NOT EXISTS(SELECT 1 FROM w_user_auth_info WHERE uid=@mixun_uat_uid_{alias}),1,NULL);",
                f'INSERT INTO mixun_uat_guard(ok) SELECT IF({reference_guard},1,NULL);',
                f"INSERT INTO w_user_info(uid,nickname,mixun_id,user_status,member_level,status,initialized,create_time,update_time) VALUES (@mixun_uat_uid_{alias},{literal(nickname)},{literal(username)},0,0,0,0,NOW(),NOW());",
                f"INSERT INTO w_user_wallet_balance(uid,recharge_points,free_points,revenue_points,secret_money,member_level,free_points_expired_time,create_time,update_time) VALUES (@mixun_uat_uid_{alias},0,0,0,0,0,NOW(),NOW(),NOW());",
                f'INSERT INTO w_user_privacy_settings(uid) VALUES (@mixun_uat_uid_{alias});',
                f'INSERT INTO w_user_spouse_config(uid) VALUES (@mixun_uat_uid_{alias});']
    sql += ['COMMIT;']
    # 密码在写入前已保存于访问受限目录，提交结果不明时可定向查该前缀，不重新造第二组。
    private_record = destination / 'uat-members.json'
    private_record.write_text(json.dumps({'status':'pending', 'members':members}, ensure_ascii=False, indent=2), encoding='utf-8')
    COORDINATOR.parent.mkdir(parents=True, exist_ok=True)
    with COORDINATOR.open('x', encoding='utf-8') as output:
        json.dump({'status':'pending', 'samplePrefix':prefix,'privateCredentialFile':str(private_record.relative_to(ROOT))}, output)
    try:
        mysql('\n'.join(sql), connection=connection)
    except Exception:
        private_record.write_text(json.dumps({'status':'connection-or-transaction-failed-verify-before-resume', 'members':members}, ensure_ascii=False, indent=2), encoding='utf-8')
        raise
    wanted = ','.join(literal(member['mixunId']) for member in members.values())
    rows = mysql('SELECT u.uid,u.mixun_id,i.initialized,i.user_status,w.recharge_points,w.free_points,w.revenue_points,w.secret_money,w.member_level,'
                 '(SELECT COUNT(*) FROM w_user_privacy_settings p WHERE p.uid=u.uid),'
                 '(SELECT COUNT(*) FROM w_user_spouse_config s WHERE s.uid=u.uid) '
                 'FROM w_user u JOIN w_user_info i ON i.uid=u.uid JOIN w_user_wallet_balance w ON w.uid=u.uid '
                 'WHERE u.mixun_id IN (' + wanted + ') ORDER BY u.uid;', connection=connection).splitlines()
    if len(rows) != 3 or {line.split('\t')[1] for line in rows} != {member['mixunId'] for member in members.values()}:
        raise RuntimeError('样本事务后记录数不符，停止')
    for line in rows:
        uid, username, *state = line.split('\t')
        if any(float(value) != 0 for value in state[:7]) or state[7:] != ['1','1']:
            raise RuntimeError('样本关联状态/零余额前提不符，停止')
        members[username[-1]]['uid'] = uid
    private_record.write_text(json.dumps({'status':'committed', 'members':members}, ensure_ascii=False, indent=2), encoding='utf-8')
    report['status'] = '已新增合成样本，未进行登录或业务验收'
    report['members'] = {alias:{key:value for key,value in member.items() if key != 'password'} for alias,member in members.items()}
    report['historicalReferenceGuardColumns'] = [table+'.'+column for table,column in reference_columns]
    report['privateCredentialFile'] = str(private_record.relative_to(ROOT))
    COORDINATOR.write_text(json.dumps({'status':'committed', 'samplePrefix':prefix,'privateCredentialFile':report['privateCredentialFile']}, ensure_ascii=False), encoding='utf-8')
    target = ROOT / '文档/项目/密询社交项目/证据/本地验收样本.json'
    target.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({key:value for key,value in report.items() if key != 'privateCredentialFile'}, ensure_ascii=False))


if __name__ == '__main__':
    main()
