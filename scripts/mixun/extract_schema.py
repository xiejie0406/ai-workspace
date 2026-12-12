"""只提取原测试备份的表结构；不搬用户数据，不连接数据库。"""
from __future__ import annotations

import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, sha, write_json


def main() -> None:
    source = Path('D:/mixun/mixun_test.sql')
    tables = {}
    current = None
    block = []
    # 流式只选择 CREATE TABLE，INSERT、账号等业务内容不会写入任何目标。
    with source.open('r', encoding='utf-8-sig', errors='replace') as stream:
        for line in stream:
            found = re.match(r'CREATE TABLE(?: IF NOT EXISTS)? `([^`]+)`', line)
            if found:
                current = found.group(1)
                block = [line]
            elif current:
                block.append(line)
            if current and re.match(r'^\).*;\s*$', line):
                ddl = ''.join(block)
                ddl = re.sub(r' AUTO_INCREMENT=\d+', '', ddl)
                tables[current] = ddl
                current, block = None, []
    if current or not tables:
        raise SystemExit('CREATE TABLE未完整提取，停止生成')
    uses = {}
    entity_root = Path('D:/mixun/app10-15/app/mixun/mixun-entity/src/main/java')
    for p in entity_root.rglob('*.java'):
        text = p.read_text(encoding='utf-8-sig', errors='replace')
        for match in re.finditer(r'@TableName\(\s*(?:value\s*=\s*)?"([^"]+)"', text):
            uses.setdefault(match.group(1), []).append(p.relative_to(entity_root).as_posix())
    missing = [{'table': name, 'entities': names} for name, names in sorted(uses.items()) if name not in tables]
    target = ROOT / 'contracts/mixun/database/legacy-schema-reference.sql'
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text('-- 仅原测试备份表结构参考；未导入、非当前数据库承诺。\n'
                      '-- 不包含 INSERT、USE、DROP 或账号凭据；缺表见项目结构核对。\n\n'
                      + '\n'.join(tables.values()), encoding='utf-8')
    report = {'source': str(source), 'sourceSha256': sha(source.read_bytes()),
              'target': target.relative_to(ROOT).as_posix(), 'targetSha256': sha(target.read_bytes()),
              'tableCount': len(tables), 'tables': sorted(tables),
              'entityTableCount': len(uses), 'missingEntityTables': missing,
              'statementPolicy': '仅CREATE TABLE；没有搬运INSERT/USE/DROP/授权语句',
              'limitation': '原测试备份的静态结构，不证明当前运行数据库，也未执行任何DDL'}
    write_json(EVIDENCE / '数据库结构核对.json', report)
    print(f'提取结构 {len(tables)} 张；实体映射 {len(uses)} 张；缺表 {len(missing)} 张；没有复制业务数据')


if __name__ == '__main__':
    main()
