"""仅补本次三合成会员的展示字段；不改认证、角色、会员、余额或历史用户。"""
from __future__ import annotations
import argparse
import json
from urllib.request import urlopen
from db_bridge import ROOT, platform_connection, mysql
from migrate_database import private_directory
from prepare_uat_members import literal


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'], config['port'], config['database']) != ('localhost',3306,'ry-vue'):
        raise RuntimeError('不接受本次明确本机库外的连接')
    evidence = ROOT / '文档/项目/密询社交项目/证据'
    members = json.loads((evidence/'本地验收样本.json').read_text(encoding='utf-8'))['members']
    plan = []
    for alias in ('A','B','C'):
        member = members[alias]
        uid = int(member['uid'])
        if uid <= 0 or not member['mixunId'].startswith('MXUAT_'):
            raise RuntimeError('样本身份不符合本次明确归属')
        image = f'http://127.0.0.1:9096/static/mixun-uat/avatar-{alias.lower()}.svg'
        with urlopen(image,timeout=10) as response:
            if response.status != 200 or b'<svg' not in response.read(4096):
                raise RuntimeError('样本头像资源不可访问')
        check = mysql(f'SELECT u.mixun_id,i.initialized,i.user_status,i.member_level FROM w_user u JOIN w_user_info i ON i.uid=u.uid WHERE u.uid={uid};',connection=connection).strip().split('\t')
        if len(check) != 4 or check[0] != member['mixunId'] or check[1] != '0':
            raise RuntimeError('样本身份/未认证前提不一致，停止')
        plan.append({'alias':alias,'uid':uid,'mixunId':member['mixunId'],'icon':image,'beforeState':check[1:]})
    report = {'status':'预检','scope':'只给本次A/B/C补本地展示头像和说明；认证/开放状态/会员/余额不变', 'members':plan}
    target = evidence/'展示样本准备.json'
    if args.execute_reviewed_plan:
        marker = ROOT/'.runtime/mixun-verification/demo-profiles.json'
        if marker.exists():
            raise RuntimeError('已存在本次展示字段准备记录，先核对，禁止自动覆盖用户改动')
        destination = private_directory()
        snapshots = {}
        for row in plan:
            uid = row['uid']
            snapshots[str(uid)] = mysql(f'SELECT uid,nickname,icon FROM w_user WHERE uid={uid}; SELECT uid,nickname,icon,personal_sign,initialized,user_status,member_level FROM w_user_info WHERE uid={uid};',connection=connection)
        (destination/'display-fields-before.json').write_text(json.dumps(snapshots,ensure_ascii=False,indent=2),encoding='utf-8')
        with marker.open('x',encoding='utf-8') as output:
            json.dump({'status':'pending','backupDirectory':str(destination.relative_to(ROOT))},output)
        sql = ["SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';",'CREATE TEMPORARY TABLE mixun_demo_profile_guard(ok INT NOT NULL) ENGINE=InnoDB;','START TRANSACTION;']
        for row in plan:
            uid = row['uid']
            sql += [f"INSERT INTO mixun_demo_profile_guard(ok) SELECT IF((SELECT COUNT(*) FROM w_user WHERE uid={uid} AND mixun_id={literal(row['mixunId'])})=1 AND (SELECT COUNT(*) FROM w_user_info WHERE uid={uid} AND initialized=0)=1,1,NULL);",
                    f"UPDATE w_user SET icon={literal(row['icon'])} WHERE uid={uid} AND mixun_id={literal(row['mixunId'])};",
                    f"UPDATE w_user_info SET icon={literal(row['icon'])},personal_sign='【本地验收样本】仅用于功能展示，未实名认证',update_time=NOW() WHERE uid={uid} AND initialized=0;"]
        sql.append('COMMIT;')
        mysql('\n'.join(sql),connection=connection)
        for row in plan:
            actual = mysql(f'SELECT i.icon,i.initialized,i.user_status,i.member_level FROM w_user_info i WHERE i.uid={row["uid"]};',connection=connection).strip().split('\t')
            if actual != [row['icon'],*row['beforeState']]:
                raise RuntimeError('展示字段或保留状态回读不一致，停止')
        report['status'] = '已写入且逐样本回读一致，待界面查看'
        marker.write_text(json.dumps({'status':'committed','backupDirectory':str(destination.relative_to(ROOT))}),encoding='utf-8')
    target.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(report,ensure_ascii=False))


if __name__ == '__main__':
    main()
