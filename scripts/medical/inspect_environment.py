"""仅查询本机原医疗库和若依库元数据；不打印凭据、不创建或修改数据。"""
from pathlib import Path
import json
import os
import subprocess
from urllib.parse import urlsplit, unquote
import yaml

ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(r'D:\1粤嵌毕设\2第三阶段项目\02项目2\uni-app\上线版本h5\medical-v1')
MYSQL = Path(r'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe')


def local_env():
    values = {}
    for line in (ROOT / '.env').read_text('utf-8-sig').splitlines():
        if '=' not in line or line.lstrip().startswith('#'):
            continue
        key, value = line.split('=', 1)
        value = value.strip().strip('"\'')
        if value:
            values[key.strip()] = value
    return values


def config(url, username, password):
    parsed = urlsplit(url.removeprefix('jdbc:'))
    if parsed.hostname not in {'localhost', '127.0.0.1', '::1'}:
        raise ValueError('非本机配置：停止自动连接')
    return {'host': parsed.hostname, 'port': parsed.port or 3306,
            'database': unquote(parsed.path.lstrip('/')), 'username': username, 'password': str(password or '')}


def query(settings, sql, database=True):
    args = [str(MYSQL), '--batch', '--raw', '--skip-column-names', '--default-character-set=utf8mb4',
            '--connect-timeout=5', '-h', settings['host'], '-P', str(settings['port']), '-u', settings['username']]
    if database:
        args += ['--database', settings['database']]
    process = subprocess.run(args, input=sql, encoding='utf-8', capture_output=True,
                             env={**os.environ, 'MYSQL_PWD': settings['password']}, timeout=30)
    if process.returncode:
        # 不回显命令、配置或数据库行内容。
        code = 'authentication' if '1045' in process.stderr else 'database-missing' if '1049' in process.stderr else 'query-error'
        raise RuntimeError(code)
    return [line.split('\t') for line in process.stdout.splitlines()]


def columns(settings):
    return query(settings, "SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,IFNULL(COLUMN_DEFAULT,'<NULL>'),EXTRA,COLUMN_KEY FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME,ORDINAL_POSITION")


def main():
    env = local_env()
    platform = config(env['RUOYI_DB_URL'], env['RUOYI_DB_USERNAME'], env['RUOYI_DB_PASSWORD'])
    source = yaml.safe_load((SOURCE / 'gec-service-systemdemo/src/main/resources/application-dev.yml').read_text('utf-8'))['spring']['datasource']
    medical = config(source['url'], source['username'], source['password'])
    results = {'date': '2026-12-06', 'operation': '仅元数据和行数查询，业务记录未读取', 'platform': {}, 'medical': {}}
    for label, settings in [('platform', platform), ('medical', medical)]:
        credential_source = '.env' if label == 'platform' else '原工程application-dev.yml'
        try:
            identity = query(settings, 'SELECT DATABASE(),VERSION();')
        except RuntimeError as error:
            same = settings['host'] == platform['host'] and settings['port'] == platform['port'] and settings['username'] == platform['username']
            if label == 'medical' and str(error) == 'authentication' and same:
                settings['password'] = platform['password']
                credential_source = '同一本机服务当前.env凭据'
                try:
                    identity = query(settings, 'SELECT DATABASE(),VERSION();')
                except RuntimeError as second:
                    results[label] = {'connected': False, 'database': settings['database'], 'reason': str(second)}
                    continue
            else:
                results[label] = {'connected': False, 'database': settings['database'], 'reason': str(error)}
                continue
        results[label] = {'connected': True, 'host': settings['host'], 'port': settings['port'],
                          'database': identity[0][0], 'version': identity[0][1], 'credentialSource': credential_source,
                          'tables': query(settings, 'SELECT TABLE_NAME,ENGINE FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME'),
                          'columns': columns(settings),
                          'indexes': query(settings, 'SELECT TABLE_NAME,INDEX_NAME,NON_UNIQUE,SEQ_IN_INDEX,COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME,INDEX_NAME,SEQ_IN_INDEX')}
        if label == 'medical':
            counts = {}
            for table, _ in results[label]['tables']:
                if not table.replace('_', '').isalnum():
                    continue
                counts[table] = int(query(settings, f'SELECT COUNT(*) FROM `{table}`')[0][0])
            results[label]['rowCounts'] = counts
        else:
            results[label]['medicalMenus'] = query(settings, "SELECT menu_id,parent_id,path,component,perms FROM sys_menu WHERE path='medical' OR component LIKE 'medical/%'")
            results[label]['testAccounts'] = query(settings, "SELECT user_id,user_name,status,del_flag FROM sys_user WHERE user_name IN ('admin','medical_uat_patient','medical_uat_patient_b')")
    output = ROOT / '.runtime/medical-live-schema.json'
    output.write_text(json.dumps(results, ensure_ascii=False, indent=2) + '\n', 'utf-8')
    print(json.dumps({label: {'connected': results[label].get('connected'), 'database': results[label].get('database'),
                              'tables': len(results[label].get('tables', [])), 'reason': results[label].get('reason')}
                      for label in ('platform', 'medical')}, ensure_ascii=True))


if __name__ == '__main__':
    main()
