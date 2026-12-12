"""密询迁移使用当前若依连接；秘密仅在子进程环境中传递，不打印配置值。"""
from __future__ import annotations

import json
import os
import re
import subprocess
from pathlib import Path
from urllib.parse import urlsplit, unquote

ROOT = Path(__file__).resolve().parents[2]
MYSQL = Path('C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe')


def platform_connection() -> tuple[dict, dict]:
    values = {}
    for line in (ROOT / '.env').read_text(encoding='utf-8-sig').splitlines():
        match = re.match(r'^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$', line)
        if match:
            value = match.group(2).strip()
            if len(value) > 1 and value[0] == value[-1] and value[0] in "\"'":
                value = value[1:-1]
            values[match.group(1)] = value
    values.update({key: os.environ[key] for key in ('RUOYI_DB_URL', 'RUOYI_DB_USERNAME', 'RUOYI_DB_PASSWORD') if key in os.environ})
    jdbc = values.get('RUOYI_DB_URL', '')
    if not jdbc.startswith('jdbc:mysql://'):
        raise RuntimeError('当前若依JDBC连接未明确，停止')
    parsed = urlsplit(jdbc[5:])
    database = unquote(parsed.path.lstrip('/'))
    if not re.fullmatch(r'[A-Za-z0-9_-]+', database):
        raise RuntimeError('数据库名称不符合明确标识限制')
    config = {'host': parsed.hostname, 'port': parsed.port or 3306,
              'database': database, 'user': values.get('RUOYI_DB_USERNAME', '')}
    if not config['host'] or not config['user'] or not values.get('RUOYI_DB_PASSWORD'):
        raise RuntimeError('当前若依连接缺少必要配置')
    environment = os.environ.copy()
    environment['MYSQL_PWD'] = values['RUOYI_DB_PASSWORD']
    return config, environment


def mysql(sql: str, *, database: bool = True, connection: tuple[dict, dict] | None = None) -> str:
    config, environment = connection if connection is not None else platform_connection()
    arguments = [str(MYSQL), '--no-defaults', '--batch', '--raw', '--skip-column-names',
                 '--default-character-set=utf8mb4', '--connect-timeout=10',
                 '--host', config['host'], '--port', str(config['port']), '--user', config['user']]
    if database:
        arguments += ['--database', config['database']]
    result = subprocess.run(arguments, input=sql.encode('utf-8'), stdout=subprocess.PIPE,
                            stderr=subprocess.PIPE, env=environment, timeout=120)
    if result.returncode:
        # MySQL错误可能含真实行值，只暴露错误编号，禁止将完整stderr写进报告/聊天。
        errors = re.findall(rb'ERROR\s+(\d+)\s*\(([A-Z0-9]+)\)', result.stderr)
        raise RuntimeError('MySQL操作失败：' + repr([(a.decode(), b.decode()) for a, b in errors]))
    return result.stdout.decode('utf-8-sig')


def inspect() -> None:
    config, _ = platform_connection()
    lines = mysql("SELECT DATABASE(),VERSION(),@@port; SELECT table_name,table_rows FROM information_schema.tables WHERE table_schema=DATABASE() ORDER BY table_name;").splitlines()
    rows = [line.split('\t') for line in lines]
    report = {'connection': {key: value for key, value in config.items() if key != 'user'},
              'server': rows[0], 'tables': [{'table': row[0], 'estimatedRows': row[1]} for row in rows[1:]]}
    target = ROOT / '文档/项目/密询社交项目/证据/数据库迁移/目标库只读核对.json'
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({'connection': report['connection'], 'server': rows[0], 'tableCount': len(rows)-1,
                      'mixunRelated': [row for row in rows[1:] if row[0].startswith(('mixun_', 'mx_', 'w_', 'm_'))]}, ensure_ascii=False))


if __name__ == '__main__':
    inspect()
