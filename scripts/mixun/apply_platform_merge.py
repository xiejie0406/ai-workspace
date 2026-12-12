"""固定复核版本增量合并菜单字典；私有备份，单连接事务，不赋角色。"""
from __future__ import annotations
import argparse
import hashlib
import json
import re
import subprocess
from db_bridge import ROOT, MYSQL, platform_connection, mysql
from migrate_database import private_directory

SQL = ROOT / 'contracts/mixun/database/ruoyi-platform-merge.sql'
APPROVED_HASH = 'fc47eb291c34262b3bf7a56629e024e03be5f24d734856707cfc51f55430dc5c'
REPORT = ROOT / '文档/项目/密询社交项目/证据/数据库迁移/菜单字典合并结果.json'


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    raw = SQL.read_bytes()
    if hashlib.sha256(raw).hexdigest() != APPROVED_HASH:
        raise RuntimeError('菜单字典SQL与独立复核版本不符')
    connection = platform_connection()
    config, environment = connection
    if (config['host'], config['port'], config['database']) != ('localhost', 3306, 'ry-vue'):
        raise RuntimeError('目标与本次明确的本机3306/ry-vue不符')
    engines = mysql("SELECT table_name,engine FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('sys_menu','sys_dict_type','sys_dict_data');", connection=connection).splitlines()
    if len(engines) != 3 or any(line.split('\t')[1] != 'InnoDB' for line in engines):
        raise RuntimeError('平台3表未全部核实为事务引擎')
    def counts():
        sql = "SELECT COUNT(*) FROM sys_menu; SELECT COUNT(*) FROM sys_dict_type; SELECT COUNT(*) FROM sys_dict_data; SELECT COUNT(*) FROM sys_role_menu; SELECT COUNT(*) FROM sys_menu WHERE component LIKE 'mixun/%';"
        return list(map(int, mysql(sql, connection=connection).splitlines()))
    before = counts()
    report = {'status': '预检', 'sqlSha256': APPROVED_HASH, 'target': {key: config[key] for key in ('host', 'port', 'database')},
              'beforeCounts': dict(zip(('menus','dictTypes','dictRows','roleMenuAssignments','mixunPages'), before)),
              'roleWrites': 0, 'existingRowUpdates': 0}
    if args.execute_reviewed_plan:
        destination = private_directory()
        backup = destination / 'platform-menu-dictionary-before.sql'
        with backup.open('wb') as output:
            result = subprocess.run([str(MYSQL.with_name('mysqldump.exe')), '--no-defaults', '--skip-triggers',
                                     '--no-tablespaces', '--set-gtid-purged=OFF', '--column-statistics=0', '--single-transaction',
                                     '--host', config['host'], '--port', str(config['port']), '--user', config['user'],
                                     config['database'], 'sys_menu', 'sys_dict_type', 'sys_dict_data'],
                                    stdout=output, stderr=subprocess.PIPE, env=environment, timeout=120)
        if result.returncode or not backup.stat().st_size:
            raise RuntimeError('平台菜单字典私有备份失败，未执行合并')
        report['privateBackupDirectory'] = str(destination.relative_to(ROOT))
        report['backupSha256'] = hashlib.sha256(backup.read_bytes()).hexdigest()
        report['status'] = '合并进行中'
        REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
        # 不启用force，任何guard/SQL错误断开，未提交事务由MySQL回滚。
        result = subprocess.run([str(MYSQL), '--no-defaults', '--binary-mode', '--skip-reconnect',
                                 '--default-character-set=utf8mb4', '--host', config['host'], '--port', str(config['port']),
                                 '--user', config['user'], '--database', config['database']],
                                input=raw, capture_output=True, env=environment, timeout=120)
        if result.returncode:
            report['status'] = '合并失败，需回读事务结果'
            report['errorCodes'] = [code.decode() for code in re.findall(rb'ERROR\s+(\d+)', result.stderr)]
            REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
            raise RuntimeError('菜单字典合并失败；不输出潜在个人/配置错误正文')
        report['afterCounts'] = dict(zip(('menus','dictTypes','dictRows','roleMenuAssignments','mixunPages'), counts()))
        report['status'] = '事务已完成，待独立回读及后台导航/权限验证'
    REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({key: value for key, value in report.items() if 'Backup' not in key}, ensure_ascii=False))


if __name__ == '__main__':
    main()
