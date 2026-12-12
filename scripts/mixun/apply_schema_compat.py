"""仅补已复核的密询缺列/技术表；预检存在项结构，默认不执行。"""
from __future__ import annotations

import argparse
import hashlib
import json
import re

from db_bridge import ROOT, platform_connection, mysql
from migrate_database import statements, APPROVED_SOURCE_SHA256

SQL_ROOT = ROOT / 'ruoyi-backend/ruoyi-mixun/src/main/resources/db/sql'
FILES = ['mixun-schema-compat.sql', 'mixun-local-event.sql', 'mixun-chat-delivery.sql']
EXPECTED_HASHES = {
    'mixun-schema-compat.sql': '3e03164440cc23e96cfebebd8ffab47fd80479cdab990ca9c3cd2598c885597a',
    'mixun-local-event.sql': '01f173534fac5460a3730ca9bd343021870adb0fdaeb9b8a41efd71dbcaa4a40',
    'mixun-chat-delivery.sql': '7f7ccb5fbb0350c35a48c0c4d967c1db0b4b920bc71b30d52e846480cdb1e06a',
}
EXPECTED_COLUMNS = {
    ('w_app_sms_test_mobile', 'create_by'), ('w_app_sms_test_mobile', 'create_time'),
    ('w_app_sms_test_mobile', 'update_by'), ('w_app_sms_test_mobile', 'update_time'),
    ('w_single_bottle_user', 'status'), ('w_single_bottle_user', 'member_times'),
    ('w_user', 'unlock_time'), ('w_user', 'gag_status'), ('w_user', 'talk_status'),
    ('w_user_complain_info', 'related_id'), ('w_user_info', 'personal_sign'),
}
NEW_TABLES = {'w_nearby_talk_group', 'mixun_local_event', 'w_mixun_chat_request', 'w_mixun_chat_delivery'}
ALTER_TABLES = {'w_app_sms_test_mobile', 'w_single_bottle_user', 'w_user', 'w_user_complain_info', 'w_user_info'}
EVIDENCE = ROOT / '文档/项目/密询社交项目/证据/数据库迁移/兼容结构补齐.json'


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if config['host'] not in ('localhost', '127.0.0.1') or config['database'] != 'ry-vue':
        raise RuntimeError('只接受明确的本机ry-vue')
    original = EVIDENCE.with_name('原业务数据导入结果.json')
    if not original.is_file() or json.loads(original.read_text(encoding='utf-8'))['state'] != 'verified':
        raise RuntimeError('原业务数据迁移尚未逐表核对通过')
    baseline = json.loads(original.read_text(encoding='utf-8'))
    if baseline['target'] != {key: config[key] for key in ('host', 'port', 'database')} or baseline['sourceSha256'] != APPROVED_SOURCE_SHA256:
        raise RuntimeError('原数据迁移目标或来源与本次连接不一致')
    current = {}
    for row in mysql('SELECT table_name,column_name,data_type,is_nullable,COALESCE(character_maximum_length,0) '
                     'FROM information_schema.columns WHERE table_schema=DATABASE();', connection=connection).splitlines():
        table, column, kind, nullable, length = row.split('\t')
        current.setdefault(table, {})[column] = (kind.lower(), nullable, int(length))
    plan, existing, seen_columns, seen_tables = [], [], set(), set()
    hashes = {}
    for filename in FILES:
        path = SQL_ROOT / filename
        hashes[filename] = hashlib.sha256(path.read_bytes()).hexdigest()
        if hashes[filename] != EXPECTED_HASHES[filename]:
            raise RuntimeError('DDL与独立复核版本不一致：' + filename)
        for statement in statements(path):
            alter = re.fullmatch(r'ALTER TABLE `([\w]+)`\s+(.+)', statement, re.I | re.S)
            create = re.match(r'CREATE TABLE(?: IF NOT EXISTS)? `?([\w]+)`?\s*\(', statement, re.I)
            if alter:
                table = alter[1]
                if table not in ALTER_TABLES or table not in current:
                    raise RuntimeError('ALTER不符合目标白名单或缺前置表')
                additions = re.findall(r"ADD COLUMN `([\w]+)` ((?:VARCHAR\(255\)|INT|BIGINT|DATETIME|TEXT) NULL COMMENT '[^']*')", alter[2], re.I)
                if not additions or re.sub(r"ADD COLUMN `[\w]+` (?:VARCHAR\(255\)|INT|BIGINT|DATETIME|TEXT) NULL COMMENT '[^']*'", '', alter[2], flags=re.I).strip(' ,\r\n\t'):
                    raise RuntimeError('ALTER含未审查操作')
                for column, definition in additions:
                    if (table, column) not in EXPECTED_COLUMNS or (table, column) in seen_columns:
                        raise RuntimeError('列不在已审白名单或重复声明')
                    seen_columns.add((table, column))
                    expected = definition.split()[0].lower()
                    if column in current[table]:
                        actual = current[table][column]
                        if actual[0] != expected.split('(')[0] or actual[1] != 'YES' or (expected == 'varchar(255)' and actual[2] != 255):
                            raise RuntimeError('已存在兼容列结构不一致：' + table + '.' + column)
                        existing.append(table + '.' + column)
                    else:
                        plan.append({'object': table + '.' + column, 'sql': f'ALTER TABLE `{table}` ADD COLUMN `{column}` {definition}'})
            elif create:
                table = create[1]
                if table not in NEW_TABLES:
                    raise RuntimeError('CREATE不符合技术表白名单')
                if table in seen_tables:
                    raise RuntimeError('CREATE重复声明')
                seen_tables.add(table)
                if table in current:
                    # 不能把未核实的已有表当成正确；继续执行需先专项核对其完整结构。
                    raise RuntimeError('技术表已存在，需先核对完整结构：' + table)
                plan.append({'object': table, 'sql': statement})
            else:
                raise RuntimeError('DDL含未审查语句')
    if seen_columns != EXPECTED_COLUMNS or seen_tables != NEW_TABLES:
        raise RuntimeError('DDL未完整覆盖已审列与表')
    report = {'status': '预检', 'target': {key: config[key] for key in ('host', 'port', 'database')},
              'sourceHashes': hashes, 'existingEquivalentColumns': existing,
              'plannedObjects': [item['object'] for item in plan], 'executedObjects': []}
    def save():
        EVIDENCE.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    save()
    if args.execute_reviewed_plan:
        for item in plan:
            report['pendingObject'] = item['object']
            save()
            try:
                mysql("SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';\n" + item['sql'] + ';', connection=connection)
            except Exception:
                report['status'] = '失败，保留已执行及待核对位置'
                save()
                raise
            report['executedObjects'].append(item['object'])
        report.pop('pendingObject', None)
        report['status'] = 'DDL已执行，待独立结构回读与业务验证'
        save()
    print(json.dumps({key: report[key] for key in ('status', 'plannedObjects', 'executedObjects')}, ensure_ascii=False))


if __name__ == '__main__':
    main()
