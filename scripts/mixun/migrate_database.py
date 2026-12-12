"""显式白名单迁移：默认只预检；执行前必须独立复核计划。绝不执行备份中的DROP/USE/授权。"""
from __future__ import annotations

import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import subprocess
import uuid

from db_bridge import ROOT, MYSQL, platform_connection, mysql

SOURCE = Path('D:/mixun/mixun.sql')
APPROVED_SOURCE_SHA256 = '41d1b5d3211a8d6326c5b669f9f898e06d154cc41132c1eb77fa2f19dfb046ce'
PRIVATE = ROOT / '.runtime/mixun-migration'
REPORT = ROOT / '文档/项目/密询社交项目/证据/数据库迁移/导入预检.json'
SCHEMA_ONLY = {'w_mini_app_info', 'w_tiktok_pay_mch_config', 'w_wx_pay_mch_config'}
IMPORT_MODE = 'STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO'


def statements(path):
    """逐字符识别SQL引号与注释；分号仅在语句外生效，不信任逐行分割。"""
    buffer, quote, escaped, block = [], None, False, False
    with path.open(encoding='utf-8-sig', errors='strict') as stream:
        for line in stream:
            index = 0
            while index < len(line):
                char = line[index]
                following = line[index:index+2]
                if block:
                    if following == '*/':
                        block = False
                        buffer.append(' ')
                        index += 2
                    else:
                        index += 1
                    continue
                if quote:
                    buffer.append(char)
                    if escaped:
                        escaped = False
                    elif char == '\\':
                        escaped = True
                    elif char == quote:
                        if index + 1 < len(line) and line[index+1] == quote:
                            buffer.append(quote)
                            index += 1
                        else:
                            quote = None
                    index += 1
                    continue
                if following == '/*':
                    block = True
                    index += 2
                elif char == '#' or (following == '--' and (index+2 == len(line) or line[index+2].isspace())):
                    buffer.append('\n')
                    break
                elif char in "'\"`":
                    quote = char
                    buffer.append(char)
                    index += 1
                elif char == ';':
                    statement = ''.join(buffer).strip()
                    buffer.clear()
                    if statement:
                        yield statement
                    index += 1
                else:
                    buffer.append(char)
                    index += 1
    if quote or block or ''.join(buffer).strip():
        raise RuntimeError('备份语句边界不完整，停止；不输出行内容')


def validate_values(value):
    # 只接受普通转义字符串、数字、NULL以及tuple分隔符。函数/子查询/附加SQL一律拒绝。
    token = re.compile(r"\s+|'(?:\\[\s\S]|''|[^'\\])*'|NULL\b|[-+]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][-+]?\d+)?|[(),]", re.I)
    cursor, depth, rows = 0, 0, 0
    for match in token.finditer(value):
        if match.start() != cursor:
            raise RuntimeError('INSERT含非白名单值表达式，停止；不输出值')
        cursor = match.end()
        if match[0] == '(':
            if depth:
                raise RuntimeError('INSERT含嵌套表达式')
            depth, rows = 1, rows + 1
        elif match[0] == ')':
            if depth != 1:
                raise RuntimeError('INSERT元组括号无效')
            depth = 0
    if depth or cursor != len(value) or not value.lstrip().startswith('(') or not value.rstrip().endswith(')'):
        raise RuntimeError('INSERT值语法未完整识别，停止')
    return rows


def prepare():
    connection = platform_connection()
    if hashlib.sha256(SOURCE.read_bytes()).hexdigest() != APPROVED_SOURCE_SHA256:
        raise RuntimeError('原库备份与已审查版本不同，停止')
    structures, inserts, skipped, counts, row_counts = {}, {}, Counter(), Counter(), Counter()
    for statement in statements(SOURCE):
        create = re.match(r'^CREATE TABLE\s+`([A-Za-z0-9_]+)`\s*\(', statement, re.I)
        insert = re.match(r'^INSERT INTO\s+`([A-Za-z0-9_]+)`\s+VALUES\s*(.*)$', statement, re.I | re.S)
        if create:
            name = create[1]
            if name.startswith(('w_', 'm_')) or name == 'location_squre501':
                if name in structures:
                    raise RuntimeError('重复建表声明：' + name)
                # 不允许DDL包含外部执行能力；仅允许原有表定义。
                if re.search(r'\b(?:DATA\s+DIRECTORY|INDEX\s+DIRECTORY|TABLESPACE|CONNECTION|SELECT|REFERENCES)\b', statement, re.I):
                    raise RuntimeError('DDL需额外审查：' + name)
                if not re.search(r'ENGINE\s*=\s*InnoDB\b', statement, re.I):
                    raise RuntimeError('非事务引擎需额外审查：' + name)
                structures[name] = statement
            else:
                skipped['platformSchema'] += 1
        elif insert:
            name = insert[1]
            if name.startswith(('w_', 'm_')) or name == 'location_squre501':
                if name not in structures:
                    raise RuntimeError('业务INSERT缺前置结构：' + name)
                if name in SCHEMA_ONLY:
                    skipped['providerConfigRows'] += 1
                else:
                    row_counts[name] += validate_values(insert[2])
                    inserts.setdefault(name, []).append(statement)
                    counts[name] += 1
            else:
                skipped['platformRows'] += 1
        elif re.fullmatch(r'DROP TABLE IF EXISTS `\w+`', statement, re.I):
            skipped['sourceDropNeverExecuted'] += 1
        elif re.fullmatch(r'SET (?:NAMES utf8mb4|FOREIGN_KEY_CHECKS\s*=\s*[01])', statement, re.I):
            skipped['sourceSessionSettings'] += 1
        else:
            raise RuntimeError('发现未列入白名单的语句，停止；不输出语句内容')
    if len(structures) != 77 or not counts or not SCHEMA_ONLY.issubset(structures):
        raise RuntimeError('白名单或配置隔离不完整')
    existing = set(mysql('SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE();', connection=connection).splitlines())
    collision = sorted(existing & structures.keys())
    config, _ = connection
    report = {'status': '预检，不代表已导入', 'source': str(SOURCE),
              'sourceSha256': hashlib.sha256(SOURCE.read_bytes()).hexdigest(),
              'target': {key: config[key] for key in ('host', 'port', 'database')},
              'schemaTables': sorted(structures), 'schemaOnly': sorted(SCHEMA_ONLY),
              'insertStatements': dict(sorted(counts.items())), 'skipped': dict(skipped),
              'expectedRows': {name: row_counts[name] for name in sorted(structures)},
              'importSessionSqlMode': IMPORT_MODE,
              'existingTargetTableCount': len(existing), 'collisions': collision,
              'policy': '不执行源DROP/USE/系统表写入；业务表已存在则停止，不覆盖、不自动重入；提供商配置只建结构'}
    if report['sourceSha256'] != APPROVED_SOURCE_SHA256:
        raise RuntimeError('预检期间源备份发生变化，停止')
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({'schemaTables': len(structures), 'dataStatements': sum(counts.values()),
                      'schemaOnly': sorted(SCHEMA_ONLY), 'collisions': collision}, ensure_ascii=False), flush=True)
    if collision:
        raise RuntimeError('目标存在同名业务表；停止，需按执行记录定向恢复')
    return structures, inserts, report, connection


def private_directory():
    destination = PRIVATE / uuid.uuid4().hex
    destination.mkdir(parents=True, exist_ok=False)
    sid = subprocess.check_output(['powershell.exe', '-NoProfile', '-Command',
                                  '[System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value'], text=True).strip()
    if not re.fullmatch(r'S-1-[\d-]+', sid):
        raise RuntimeError('无法核实当前Windows身份')
    result = subprocess.run(['icacls.exe', str(destination), '/inheritance:r', '/grant:r',
                             f'*{sid}:(OI)(CI)F', '*S-1-5-18:(OI)(CI)F'], capture_output=True)
    if result.returncode:
        raise RuntimeError('私有目录ACL设置失败')
    return destination


def execute(structures, inserts, report, connection):
    config, environment = connection
    if report['target'] != {key: config[key] for key in ('host', 'port', 'database')}:
        raise RuntimeError('执行连接快照与已预检目标不符')
    if config['host'] not in ('localhost', '127.0.0.1') or config['database'] != 'ry-vue':
        raise RuntimeError('执行目标必须是本次明确的本机ry-vue')
    destination = private_directory()
    connection_args = ['--host', config['host'], '--port', str(config['port']), '--user', config['user']]
    backup = destination / 'target-before-schema.sql'
    with backup.open('wb') as output:
        result = subprocess.run([str(MYSQL.with_name('mysqldump.exe')), '--no-defaults',
                                 '--no-data', '--skip-triggers', '--no-tablespaces', '--set-gtid-purged=OFF',
                                 '--column-statistics=0', *connection_args, config['database']],
                                stdout=output, stderr=subprocess.PIPE, env=environment, timeout=120)
    if result.returncode or not backup.stat().st_size:
        raise RuntimeError('目标结构私有备份失败，未执行DDL')
    state = {'sourceSha256': report['sourceSha256'], 'target': report['target'], 'createdTables': [],
             'state': 'creating', 'backupSha256': hashlib.sha256(backup.read_bytes()).hexdigest()}
    state_path = destination / 'execution.json'
    def save():
        state_path.write_text(json.dumps(state, ensure_ascii=False, indent=2), encoding='utf-8')
    save()
    # 一表一记录；DDL不具事务性，任何失败后保留位置且不自动删表。
    for name, ddl in structures.items():
        state['pendingTable'] = name
        save()
        try:
            mysql(f"SET SESSION sql_mode='{IMPORT_MODE}';\n" + ddl + ';', connection=connection)
        except Exception:
            state['state'] = 'ddl-failed-verify-pending-table-before-resume'
            save()
            raise
        state['createdTables'].append(name)
        state.pop('pendingTable', None)
        save()
    state['state'] = 'data-transaction-pending'
    save()
    data = destination / 'business-data.sql'
    with data.open('w', encoding='utf-8', newline='\n') as output:
        output.write(f"SET NAMES utf8mb4;\nSET SESSION sql_mode='{IMPORT_MODE}';\nSTART TRANSACTION;\n")
        for name in structures:
            for statement in inserts.get(name, []):
                output.write(statement + ';\n')
        # 业务身份关系保留；历史第三方会话凭据不在新环境复用。
        output.write('UPDATE `w_user` SET `session_key`=NULL;\n')
        output.write('COMMIT;\n')
    # --binary-mode禁止客户端命令，失败不force，断开时未提交事务回滚。
    with data.open('rb') as source:
        result = subprocess.run([str(MYSQL), '--no-defaults', '--binary-mode', '--skip-reconnect',
                                 '--default-character-set=utf8mb4', *connection_args, '--database', config['database']],
                                stdin=source, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                                env=environment, timeout=1200)
    if result.returncode:
        state['state'] = 'data-transaction-failed-verify-before-resume'
        save()
        raise RuntimeError('数据事务失败，需定向核对；错误正文含潜在个人数据，不输出')
    state['state'] = 'data-committed-verifying'
    save()
    count_sql = ' UNION ALL '.join(f"SELECT '{name}',COUNT(*) FROM `{name}`" for name in structures)
    actual = {parts[0]: int(parts[1]) for line in mysql(count_sql + ';', connection=connection).splitlines() if (parts := line.split('\t'))}
    mismatch = [name for name in structures if actual[name] != report['expectedRows'][name]]
    state['state'] = 'verified' if not mismatch else 'row-count-mismatch'
    state['actualRows'] = actual
    save()
    public = {**state, 'privateExecutionDirectory': str(destination.relative_to(ROOT)),
              'mismatches': mismatch, 'platformTableWrites': 0,
              'scope': '仅原业务白名单数据，缺表/字段及菜单字典尚需单独补齐，不代表业务验收通过'}
    target = REPORT.with_name('原业务数据导入结果.json')
    target.write_text(json.dumps(public, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({'state': state['state'], 'createdTables': len(structures), 'importedRows': sum(actual.values()),
                      'mismatches': mismatch, 'platformTableWrites': 0}, ensure_ascii=False), flush=True)
    if mismatch:
        raise RuntimeError('导入行数不符，停止后续步骤')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    options = parser.parse_args()
    structures, inserts, report, connection = prepare()
    if options.execute_reviewed_plan:
        execute(structures, inserts, report, connection)


if __name__ == '__main__':
    main()
