"""密询生产/测试备份结构与当前代码的只读对账。仅落结构、计数及哈希，不解码INSERT值。"""
from __future__ import annotations

import hashlib
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

from source_audit import ROOT, EVIDENCE, write_json

MODULE = ROOT / 'ruoyi-backend/ruoyi-mixun'
JAVA = MODULE / 'src/main/java'


def digest(value: bytes) -> str:
    return hashlib.sha256(value).hexdigest()


def default_summary(definition: str) -> dict | None:
    match = re.search(r"\bDEFAULT\s+(NULL|CURRENT_TIMESTAMP(?:\(\d*\))?|[-+]?\d+(?:\.\d+)?|b'[01]+'|'(?:''|\\.|[^'])*')", definition, re.I)
    if not match:
        return None
    value = match[1]
    if value.upper() == 'NULL':
        return {'kind': 'null'}
    if value.startswith("'"):
        return {'kind': 'empty-string'} if value == "''" else {'kind': 'nonempty-literal-redacted', 'sha256': digest(value.encode())}
    return {'kind': 'expression-or-number', 'value': value}


def parse_table(name: str, ddl: str, start: int, end: int) -> dict:
    columns = {}
    indexes = []
    foreign = []
    for line in ddl.splitlines()[1:]:
        column = re.match(r'^\s*`?([A-Za-z_][\w]*)`?\s+(.+?)\s*,?$', line)
        if column and column[1].lower() in ('primary', 'unique', 'key', 'index', 'constraint', 'foreign', 'check'):
            column = None
        if column:
            field, definition = column.groups()
            kind = re.match(r'([a-z]+)(\([^)]*\))?(?:\s+(unsigned))?', definition, re.I)
            if not kind:
                raise ValueError(f'无法识别列类型：{name}.{field}')
            base = kind[1].lower()
            parameters = kind[2] or ''
            enum_count = len(re.findall(r"'(?:''|\\.|[^'])*'", parameters)) if base in ('enum', 'set') else None
            if enum_count is not None:
                parameters = ''  # 不将任意字符串字面量带入报告。
            item = {'name': field, 'sqlType': base + parameters + (' unsigned' if kind[3] else ''),
                    'baseType': base, 'nullable': not bool(re.search(r'\bNOT NULL\b', definition, re.I)),
                    'autoIncrement': bool(re.search(r'\bAUTO_INCREMENT\b', definition, re.I)),
                    'default': default_summary(definition)}
            if enum_count is not None:
                item['enumOptionCount'] = enum_count
            charset = re.search(r'CHARACTER SET\s+(\w+)', definition, re.I)
            collation = re.search(r'COLLATE\s+(\w+)', definition, re.I)
            if charset:
                item['characterSet'] = charset[1]
            if collation:
                item['collation'] = collation[1]
            columns[field] = item
            continue
        index = re.match(r'^\s*(PRIMARY KEY|UNIQUE(?: (?:KEY|INDEX))?|(?:FULLTEXT |SPATIAL )?(?:KEY|INDEX))\s*(?:`?([A-Za-z_][\w]*)`?)?\s*\((.+)\)', line, re.I)
        if index:
            indexes.append({'kind': index[1].upper(), 'name': index[2] or 'PRIMARY',
                            'columns': [m[1] for part in index[3].split(',') if (m := re.match(r'\s*`?([A-Za-z_][\w]*)`?', part))]})
        fk = re.search(r'CONSTRAINT\s+`([^`]+)`\s+FOREIGN KEY\s*\((.*?)\)\s+REFERENCES\s+`([^`]+)`\s*\((.*?)\)', line, re.I)
        if fk:
            foreign.append({'name': fk[1], 'columns': re.findall(r'`([^`]+)`', fk[2]),
                            'referencedTable': fk[3], 'referencedColumns': re.findall(r'`([^`]+)`', fk[4])})
    for index in indexes:
        if index['kind'] == 'PRIMARY KEY':
            for field in index['columns']:
                if field in columns:
                    columns[field]['nullable'] = False
    tail = ddl.rsplit('\n', 2)[-2:]
    tail = ' '.join(tail)
    options = {}
    for label, expression in [('engine', r'ENGINE\s*=\s*(\w+)'), ('characterSet', r'(?:DEFAULT )?(?:CHARSET|CHARACTER SET)\s*=\s*(\w+)'), ('collation', r'COLLATE\s*=\s*(\w+)')]:
        match = re.search(expression, tail, re.I)
        if match:
            options[label] = match[1]
    signature = {'columns': columns, 'indexes': indexes, 'foreignKeys': foreign, 'options': options}
    return {'name': name, 'sourceLines': [start, end], **signature,
            'structureSha256': digest(json.dumps(signature, sort_keys=True, ensure_ascii=False).encode())}


def load_dump(path: Path) -> dict:
    tables = {}
    hasher = hashlib.sha256()
    current = None
    block = []
    start = 0
    statements = Counter()
    insert_counts = Counter()
    objects = []
    with path.open('rb') as stream:
        for number, raw in enumerate(stream, 1):
            hasher.update(raw)
            if current:
                line = raw.decode('utf-8-sig', errors='replace')
                block.append(line)
                if re.match(r'^\)\s*.*;\s*$', line):
                    tables[current] = parse_table(current, ''.join(block), start, number)
                    current, block = None, []
                continue
            create = re.match(rb'\s*CREATE TABLE(?: IF NOT EXISTS)?\s+`?([A-Za-z_][\w]*)`?', raw, re.I)
            if create:
                current = create[1].decode('utf-8')
                block = [raw.decode('utf-8-sig', errors='replace')]
                start = number
                statements['CREATE TABLE'] += 1
                continue
            # INSERT行只读取语句前缀中的表名，绝不解码、保存或打印任何VALUES值。
            insert = re.match(rb'\s*(INSERT(?: IGNORE)? INTO|REPLACE INTO)\s+`([^`]+)`', raw, re.I)
            if insert:
                statements['INSERT/REPLACE-skipped'] += 1
                insert_counts[insert[2].decode('utf-8')] += 1
            elif re.match(rb'\s*DROP TABLE', raw, re.I):
                statements['DROP TABLE-skipped'] += 1
            elif raw.lstrip().upper().startswith((b'CREATE ', b'/*!')):
                obj = re.search(rb'\b(VIEW|PROCEDURE|FUNCTION|TRIGGER|EVENT)\s+`?([A-Za-z_][\w]*)`?', raw, re.I)
                if obj:
                    objects.append({'kind': obj[1].decode().upper(), 'name': obj[2].decode(), 'sourceLine': number, 'declarationSha256': digest(raw)})
    if current or not tables:
        raise ValueError(f'结构未完整识别：{path.name}')
    return {'path': str(path), 'bytes': path.stat().st_size, 'sha256': hasher.hexdigest(),
            'tableCount': len(tables), 'statementCounts': dict(statements),
            'insertStatementCountsOnly': dict(sorted(insert_counts.items())), 'otherObjectDeclarations': objects, 'tables': tables}


def strip_java_comments(text: str) -> str:
    # 保留字符串原位，避免将URL的//误判为注释；只在内存中做源码语法分析。
    token = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*.*?\*/', re.S)
    return token.sub(lambda match: match[0] if not match[0].startswith(('//', '/*')) else '\n' * match[0].count('\n'), text)


def snake(name: str) -> str:
    return re.sub(r'(?<!^)(?=[A-Z])', '_', name).lower()


def java_models() -> tuple[dict, dict]:
    classes = {}
    for path in JAVA.rglob('*.java'):
        text = strip_java_comments(path.read_text('utf-8-sig'))
        package = re.search(r'^package\s+([\w.]+);', text, re.M)
        declaration = re.search(r'\b(?:class|enum|interface)\s+(\w+)(?:\s+extends\s+([\w.]+))?', text)
        if not package or not declaration:
            continue
        imports = {name.rsplit('.', 1)[-1]: name for name in re.findall(r'^import\s+([\w.]+);', text, re.M)}
        fqcn = package[1] + '.' + declaration[1]
        opening = text.find('{', declaration.end())
        # 计算类体深度，剔除嵌套类字段和方法内局部声明。
        depths = [0] * len(text)
        depth = 0
        quoted = None
        escaped = False
        for pos in range(opening, len(text)):
            depths[pos] = depth
            char = text[pos]
            if quoted:
                if escaped:
                    escaped = False
                elif char == '\\':
                    escaped = True
                elif char == quoted:
                    quoted = None
            elif char in ('"', "'"):
                quoted = char
            elif char == '{':
                depth += 1
            elif char == '}':
                depth -= 1
        fields = []
        previous = opening
        pattern = re.compile(r'\b(?:private|protected|public)\s+((?:(?:static|final|transient|volatile)\s+)*)((?:[\w.]+)(?:\s*<[^;=]+?>)?(?:\[\])?)\s+(\w+)\s*(?:=[^;]*)?;')
        for match in pattern.finditer(text, opening):
            prefix = text[previous:match.start()]
            previous = match.end()
            if depths[match.start()] != 1 or any(word in match[1].split() for word in ('static', 'transient')):
                continue
            if re.search(r'@TableField\([^)]*exist\s*=\s*false', prefix):
                continue
            mapping = re.findall(r'@(?:TableField|TableId)\(\s*(?:value\s*=\s*)?"([^"]+)"', prefix)
            name = match[3]
            fields.append({'property': name, 'column': mapping[-1] if mapping else snake(name),
                           'javaType': match[2], 'declaredIn': fqcn,
                           'primaryKeyAnnotation': bool(re.search(r'@TableId\b', prefix)),
                           'idStrategyAnnotation': (strategy[1] if (strategy := re.search(r'@TableId\([^)]*type\s*=\s*IdType\.(\w+)', prefix)) else None)})
        table = re.search(r'@TableName\(\s*(?:value\s*=\s*)?"([^"]+)"', text)
        parent = declaration[2]
        if parent:
            parent = imports.get(parent, parent if '.' in parent else package[1] + '.' + parent)
        classes[fqcn] = {'class': fqcn, 'source': path.relative_to(ROOT).as_posix(), 'table': table[1] if table else None,
                         'parent': parent, 'fields': fields, 'text': text}

    def inherited(name: str, seen: set | None = None) -> list:
        seen = set() if seen is None else seen
        if name not in classes or name in seen:
            return []
        seen.add(name)
        item = classes[name]
        return inherited(item['parent'], seen) + item['fields'] if item['parent'] else item['fields'][:]

    tables = defaultdict(list)
    for name, item in classes.items():
        if item['table']:
            tables[item['table']].append({'class': name, 'source': item['source'], 'fields': inherited(name)})
    return dict(tables), classes


def sql_references(classes: dict, names: set) -> tuple[dict, list]:
    references = defaultdict(list)
    columns = []
    paths = list(JAVA.rglob('*.java')) + list((MODULE / 'src/main/resources').rglob('*.xml'))
    for path in paths:
        text = path.read_text('utf-8-sig')
        cleaned = strip_java_comments(text) if path.suffix == '.java' else re.sub(r'<!--.*?-->', '', text, flags=re.S)
        for match in re.finditer(r'(?<![<\w])(?:FROM|JOIN|UPDATE|INTO|TABLE)\s+`?([a-zA-Z_][\w]*)`?', cleaned, re.I):
            table = match[1]
            if table in names or table.startswith(('w_', 'm_', 'sys_', 'mixun_')) or path.suffix == '.xml':
                item = {'source': path.relative_to(ROOT).as_posix(), 'line': cleaned.count('\n', 0, match.start()) + 1,
                        'kind': 'mapper-xml' if path.suffix == '.xml' else 'java-sql'}
                if path.suffix == '.xml':
                    namespace = re.search(r'<mapper\s+namespace="([^"]+)"', cleaned)
                    statements = list(re.finditer(r'<(?:select|insert|update|delete)\b[^>]*id="([^"]+)"', cleaned[:match.start()]))
                    if namespace and statements:
                        method = statements[-1][1]
                        item.update(mapperNamespace=namespace[1], statementId=method)
                        callers = []
                        package = namespace[1].rsplit('.', 1)[0]
                        for cl in classes.values():
                            source_text = cl['text']
                            if namespace[1] not in source_text and 'import ' + package + '.*;' not in source_text and 'package ' + package + ';' not in source_text:
                                continue
                            for call in re.finditer(r'\.\s*'+re.escape(method)+r'\s*\(', source_text):
                                callers.append({'source': cl['source'], 'line': source_text.count('\n', 0, call.start())+1})
                        item['directCallSitesCandidate'] = callers
                references[table].append(item)
        if path.suffix == '.xml':
            for mapped in re.finditer(r'<resultMap\b[^>]*type="([^"]+)"[^>]*>(.*?)</resultMap>', cleaned, re.S):
                type_name = mapped[1]
                fqcn = type_name if '.' in type_name else 'com.ruoyi.mixun.model.' + type_name
                item = classes.get(fqcn)
                if item and item['table']:
                    for column in re.findall(r'\bcolumn="([^"]+)"', mapped[2]):
                        columns.append({'table': item['table'], 'column': column, 'source': path.relative_to(ROOT).as_posix(), 'kind': 'result-map'})
    for table in references:
        unique = {(row['source'], row['line'], row['kind']): row for row in references[table]}
        references[table] = list(unique.values())
    return dict(references), columns


def business_group(name: str) -> str:
    if name == 'location_squre501':
        return '位置网格与原附近资源服务的候选数据来源，未证明换算算法'
    if 'wallet' in name or 'recharge' in name or 'withdraw' in name or 'product' in name or 'reward' in name or 'red_pack' in name:
        return '钱包、商品、积分、奖励与模拟提现'
    if 'chat' in name or 'message' in name or 'msg_notify' in name or name == 'w_file':
        return '私聊、群聊、圈子与消息'
    if 'nearby_talk' in name:
        return '动态社区'
    if '_qa_' in name:
        return '问答与解锁'
    if 'follow' in name or 'contact' in name or 'remark' in name:
        return '关注关系与通讯录'
    if 'user' in name or 'enroll' in name or 'task' in name or name == 'sys_token':
        return '会员身份、资料、隐私、治理与激励'
    return '应用配置与运营配套'


def ownership(name: str) -> str:
    if name == 'sys_token':
        return 'provider-token-cache-review'
    if name.startswith(('sys_', 'qrtz_', 'gen_')):
        return 'platform-reuse-no-source-overwrite'
    if name in {'w_wx_pay_mch_config', 'w_tiktok_pay_mch_config', 'm_app_wx_pay_info', 'w_apay_h5'}:
        return 'real-payment-config-excluded'
    return 'business-candidate'


def main() -> None:
    production = load_dump(Path('D:/mixun/mixun.sql'))
    test = load_dump(Path('D:/mixun/mixun_test.sql'))
    platform = load_dump(ROOT / 'ruoyi-backend/sql/ry_20260417.sql')
    new_ddl = [load_dump(path) for path in sorted((MODULE / 'src/main/resources/db/sql').glob('*.sql')) if path.name != 'mixun-schema-compat.sql']
    target_tables = {name: table for dump in new_ddl for name, table in dump['tables'].items()}
    prod_tables, test_tables = production['tables'], test['tables']
    models, classes = java_models()
    references, mapper_columns = sql_references(classes, set(prod_tables) | set(test_tables) | set(models))
    differences = []
    for table in sorted(set(prod_tables) & set(test_tables)):
        a, b = prod_tables[table], test_tables[table]
        if a['structureSha256'] == b['structureSha256']:
            continue
        common = set(a['columns']) & set(b['columns'])
        differences.append({'table': table, 'productionOnlyColumns': sorted(set(a['columns']) - set(b['columns'])),
                            'testOnlyColumns': sorted(set(b['columns']) - set(a['columns'])),
                            'changedColumns': [{'column': column, 'production': a['columns'][column], 'test': b['columns'][column]}
                                               for column in sorted(common) if a['columns'][column] != b['columns'][column]],
                            'indexesDiffer': a['indexes'] != b['indexes'], 'optionsDiffer': a['options'] != b['options']})
    missing_fields = []
    type_risks = []
    for table, entities in models.items():
        if table not in prod_tables:
            continue
        fields = prod_tables[table]['columns']
        for entity in entities:
            for field in entity['fields']:
                column = field['column']
                location = {**field, 'table': table, 'source': entity['source']}
                if column not in fields:
                    missing_fields.append(location)
                    continue
                sql = fields[column]
                risk = None
                if field['javaType'] == 'Long' and sql['baseType'] in ('tinyint', 'smallint', 'mediumint', 'int', 'integer'):
                    risk = 'Java Long对应32位或更小整数；按ID/金额真实范围核对，禁止盲目窄化'
                elif field['javaType'] in ('Integer', 'int') and sql['baseType'] == 'bigint':
                    risk = 'Java Integer不能覆盖BIGINT范围，需核对业务类型和DTO/SQL消费者'
                elif field['javaType'] == 'BigDecimal' and sql['baseType'] in ('float', 'double'):
                    risk = '金额或精度值使用浮点存储，需明确单位/精度并审查改DECIMAL'
                elif field['javaType'] == 'Long' and 'unsigned' in sql['sqlType'] and sql['baseType'] == 'bigint':
                    risk = '无符号BIGINT上限超过Java Long；尚未读取实际行值，需私有汇总核对范围'
                if risk:
                    type_risks.append({**location, 'sqlType': sql['sqlType'], 'risk': risk})
    mapper_missing = [item for item in mapper_columns if item['table'] in prod_tables and item['column'] not in prod_tables[item['table']]['columns']]
    compat_path = MODULE / 'src/main/resources/db/sql/mixun-schema-compat.sql'
    compat_sql = compat_path.read_text('utf-8')
    compat_columns = {(match[1], column) for match in re.finditer(r'^ALTER TABLE `([^`]+)`([^;]+);', compat_sql, re.M)
                      for column in re.findall(r'ADD COLUMN `([^`]+)`', match[2])}
    expected_columns = {(item['table'], item['column']) for item in missing_fields}
    if compat_columns != expected_columns:
        raise ValueError('兼容DDL新增字段与实际模型缺列不一致，需重新审查')
    if re.search(r'^\s*(?:INSERT|UPDATE|DELETE|DROP|TRUNCATE)\b', compat_sql, re.M | re.I):
        raise ValueError('兼容DDL出现数据或破坏语句，拒绝生成结构报告')
    candidates = []
    for name in sorted(set(prod_tables) | set(models) | set(references)):
        category = ownership(name)
        source_table = prod_tables.get(name)
        target = name if category == 'business-candidate' else ('mixun_provider_token_cache' if category == 'provider-token-cache-review' else None)
        used = name in models or name in references
        candidates.append({'sourceTable': name, 'ownership': category, 'business': business_group(name),
                           'targetTableCandidate': target, 'targetApproved': name.startswith(('w_', 'm_')) and category == 'business-candidate',
                           'existsInProductionBackup': source_table is not None, 'existsInTestBackup': name in test_tables,
                           'modelClasses': [{'class': item['class'], 'source': item['source']} for item in models.get(name, [])],
                           'sqlReferences': references.get(name, []), 'codeReferenced': used,
                           'legacyCopyOrVersionName': bool(re.search(r'(?:copy\d*|_copy|v\d+)$', name)),
                           'columnCount': len(source_table['columns']) if source_table else None,
                           'sourcePrimaryKeys': [index['columns'] for index in source_table['indexes'] if index['kind'] == 'PRIMARY KEY'] if source_table else [],
                           'recommendation': ('复用目标若依表及其账号/角色/菜单/配置，不导入源表或源行；业务枚举与新菜单逐项合并' if category == 'platform-reuse-no-source-overwrite' else
                                              '真实支付商户凭据和配置不导入运行；模拟支付沿用业务订单/钱包并固定99渠道' if category == 'real-payment-config-excluded' else
                                              '厂商访问令牌/应用凭据缓存（access_token/appid/appsecret等），不是会员会话；不迁源数据，必要时隔离改名并由运行环境重新配置' if category == 'provider-token-cache-review' else
                                              '主已核实ry-vue无w_/m_冲突，优先保留原表名/ID/关系；仅实际冲突或非业务归属再改名' if used else
                                              '未发现当前代码引用，不按备份存在直接视为必迁功能；先核实历史/备份用途')})
    stripped = defaultdict(list)
    for name in set(prod_tables) | set(models):
        if name.startswith(('w_', 'm_')):
            stripped['mixun_' + name[2:]].append(name)
    source_summaries = [{key: value for key, value in dump.items() if key != 'tables'} for dump in (production, test, platform)]
    credential_tables = ['sys_token', 'w_mini_app_info', 'w_tiktok_pay_mch_config', 'w_wx_pay_mch_config']
    allowed = sorted(name for name in prod_tables if name.startswith(('w_', 'm_')) and name not in credential_tables)
    report = {
        'status': '只读结构分析；用户已批准当前若依ry-vue建表，表/字段执行清单由主会话审查，脚本未执行DDL/DML',
        'privacyPolicy': '只解码CREATE TABLE结构；INSERT只统计语句表名前缀，未解码/保存/输出VALUES、个人行、密码、令牌或连接凭据；非空字符串默认值仅保留哈希',
        'targetContext': {'source': '主会话安全只读核实，本脚本不连接数据库', 'schema': 'ry-vue', 'mysqlVersion': '8.0.46', 'existingTableCount': 248,
                          'existingWMPrefixTables': 0, 'existingMixunOrMxPrefixTables': 0,
                          'decision': '用户本次明确授权在当前若依库建表；主决定优先保留原w_*/m_*表名/ID/关系，不全面改前缀；其他表名仍逐项核对'},
        'sources': source_summaries,
        'productionVsTest': {'productionOnlyTables': sorted(set(prod_tables) - set(test_tables)), 'testOnlyTables': sorted(set(test_tables) - set(prod_tables)),
                             'differentTableCount': len(differences), 'differences': differences},
        'productionStructure': list(prod_tables.values()),
        'newInfrastructureDdl': [{'source': dump['path'], 'sha256': dump['sha256'], 'tables': list(dump['tables'].values())} for dump in new_ddl],
        'platformReuseTables': sorted(name for name in prod_tables if ownership(name) == 'platform-reuse-no-source-overwrite'),
        'platformOfflineBaselineOverlap': sorted(set(prod_tables) & set(platform['tables'])),
        'candidateTableMappings': candidates,
        'executionCandidateLists': {
            'meaning': '供主会话制定有备份和独立审查的私有执行计划；不是本脚本已执行或全功能通过声明。历史copy表可保留结构/数据但不据此声称活跃功能。',
            'businessStructureAndPrivateDataCandidates': allowed,
            'schemaOnlyNoCredentialData': credential_tables,
            'platformNoSourceOverwrite': sorted(name for name in prod_tables if ownership(name) == 'platform-reuse-no-source-overwrite'),
            'nonPrefixedBusinessReview': ['location_squre501'],
            'newTechnicalTablesFromOfflineDdl': sorted(target_tables),
            'columnSanitizationRequired': {'w_user': ['session_key'], 'w_mini_app_info': ['app_secret', 'jiguang_secret'],
                'w_tiktok_pay_mch_config': ['mch_salt', 'mch_token'], 'w_wx_pay_mch_config': ['mch_secret', 'cert_file_content'],
                'sys_token': ['access_token', 'appsecret']},
            'sensitiveBusinessData': '会员密码/手机号/openid/unionid/身份证/提现账号/消息正文等仅在授权目标私有迁移，不进入报告或仓库；密码哈希不能统一清空或当明文展示。session_key为历史会话材料不复用。'
        },
        'reviewedFindings': [
            {'topic': '生产与测试结构', 'finding': '共有106张表结构一致，生产另有location_squre501与w_chat_circle_copy1；不能把测试备份缺表自动当生产缺表。两份备份均未识别到视图/触发器/存储过程声明。'},
            {'topic': '附近位置数据', 'finding': 'location_squre501含id/squre/w/j和city/country/county/state及squre索引，可能与旧外部附近房间换算有关，但结构不能证明经纬列含义或换算算法；不得凭猜测打通附近收费规则。'},
            {'topic': '缺字段', 'finding': 'w_app_sms_test_mobile缺create_by/create_time/update_by/update_time；w_single_bottle_user缺status/member_times；w_user缺unlock_time/gag_status/talk_status；w_user_complain_info缺related_id；w_user_info缺personal_sign。新增字段需按真实业务默认状态/可空语义决定，不用任意0替代未知。', 'evidence': 'codeCoverage.modelMissingColumns'},
            {'topic': '旧SQL表名', 'finding': '除m_app_info/m_app_update/m_app_update_file/m_user/m_user_invite_reward/w_ared/w_recharge/w_share，还发现无前缀abind/login/userinfo旧SQL引用。必须按statementId和实际调用链判定废弃或改写，不能新造这些影子表掩盖关系错误；m_app_update_file与实体w_app_update_file、m_user与w_user尤需核对。', 'evidence': 'codeCoverage.productionMissingSqlTables'},
            {'topic': '密码与账户', 'finding': 'w_user.password为varchar(255)，结构足够BCrypt；本次未查看密码行，历史格式未证明兼容。平台sys_user与会员w_user是两套身份，保留uid而不按同数字绑定管理员；旧Provider令牌不作会员token。'},
            {'topic': 'ID与关系', 'finding': '保留已有主键和外键式关联，新增ID必须核对MP TableId策略与SQL整数宽度，Long映射旧INT可能在ASSIGN_ID写入时溢出。fieldTypeRisks逐字段列出候选，不代表已读取行范围。迁移前后私有聚合核对孤儿/重复/钱包归属/订单快照/会话消息群成员，不能只COUNT。'},
            {'topic': '真实支付及第三方配置', 'finding': '商户两表和w_mini_app_info只迁结构，凭据由环境重新配置且真实支付关闭。历史订单mch_id是关联字段，可保留不因名称误删整单。sys_token不导入源数据；如需活跃使用须改名隔离并明确厂商刷新流程。'},
            {'topic': '新可靠事件', 'finding': 'mixun_local_event及w_mixun_chat_request/w_mixun_chat_delivery由模块离线DDL补建，不在旧备份；不得以旧备份没有为由省略，亦不自动执行。'}
        ],
        'compatibilityReview': {
            'ddl': 'ruoyi-backend/ruoyi-mixun/src/main/resources/db/sql/mixun-schema-compat.sql',
            'ddlSha256': digest((MODULE / 'src/main/resources/db/sql/mixun-schema-compat.sql').read_bytes()),
            'offlineCheck': {'missingColumns': len(expected_columns), 'ddlAddedColumns': len(compat_columns), 'coverageExact': True, 'noDataOrDestructiveStatements': True},
            'executed': False,
            'addColumns': '11个映射缺列均新增NULL，不回填未知状态/次数。String未知最大长度正文用TEXT；审计账号VARCHAR255；Long关联BIGINT；Integer状态INT；Date为DATETIME。',
            'createTables': [{'table': 'w_nearby_talk_group', 'reason': 'NearbyTalkApi.addTalkGroup/modifyTalkGroup/delTalkGroup/queryTalkGroup/accordingGroupQuery/addTalkGroupTalk/delTalkGroupTalk直接使用', 'id': 'BIGINT AUTO_INCREMENT对齐@TableId AUTO Long', 'uid': 'BIGINT NOT NULL，会员会话归属；普通(uid,id)索引支撑本人分组查询', 'content': 'talk_ids沿用JSON字符串LONGTEXT；group_name无来源长度约束故TEXT；不引入新唯一/FK，不填虚假数据'}],
            'deferredMissingModelTables': [
                {'tables': ['m_app_area','m_user_device_blacklist','m_user_device_white','m_user_ext_info','m_user_idcard_blacklist','m_user_invite_reward','m_user_login_record','m_user_mobile_blacklist'], 'finding': '仅模型/Mapper/同名CRUD服务或无调用声明，未发现当前Controller/API实际调用；不以补空表证明业务已实现。'},
                {'tables': ['m_app_info','m_user_wx_info'], 'finding': '旧服务/Mapper注入仍存在，当前微信/极光登录实际读w_mini_app_info；UserService中UserWxInfo查询/插入段为注释。缺少可证实活跃数据库写入链，暂不建表。'},
                {'tables': ['m_app_update'], 'finding': '旧checkUpdate方法返回AppUpdateInfo但未发现HTTP调用；AppApi.checkUpdate走checkUpdateNew，MP实体AppUpdate映射w_app_update。旧CRUD XML把m_app_update/m_app_update_file用于w实体，属遗留名称差异，不能再建影子表。'},
                {'tables': ['m_app_wx_pay_info'], 'finding': '真实支付配置，不恢复真SDK或商户凭据；无当前模拟支付运行依赖，暂不建表。'},
                {'tables': ['w_chat_circle_online_records'], 'finding': 'ChatCircleApi.saveCircleUsers仅new对象并set字段，未保存且无相关service调用；造表无法补上未实现持久化，需后续按已批准功能单独修复。'},
                {'tables': ['w_user_ad'], 'finding': 'AdApi注入IAdService但未使用save/list，用户联系广告实际请求旧外部服务；建空表不代表外部广告业务本地可用。'},
                {'tables': ['w_user_search_record'], 'finding': '存在IUserSearchRecordService与CRUD实现，未发现当前Controller/API调用，不为源码类型存在造空业务结果。'}
            ],
            'legacySql': [
                {'tables': ['abind','login','userinfo','w_recharge','w_share','w_ared'], 'classification': '不可达候选遗留，仍需功能实测反证', 'finding': '有Mapper语句及API/admin同名Service转发，但全模块Controller/API未发现调用这些转发方法；无来源DDL/实体无法可靠猜造。当前充值钱包等有效业务已用w_recharge_order/w_user_wallet_balance等正式表。'},
                {'tables': ['m_user'], 'classification': '遗留映射名错误候选', 'finding': 'Userinfo/RecordMapper.selectBuy1取icon,nickname,uid，实际会员模型是w_user；当前未见HTTP调用，不直接新建m_user或批量替换所有旧SQL。'},
                {'tables': ['m_app_update_file'], 'classification': '遗留映射名错误候选', 'finding': 'Mapper映射AppUpdateFile实际@TableName w_app_update_file；旧CRUD无已发现直接调用，现有效更新流程使用w实体MP。'},
                {'tables': ['sys_token'], 'classification': '厂商缓存，隔离审查', 'finding': '表字段证明存厂商access_token/appsecret；不得作会员会话数据导入，不以sys前缀复用平台。当前没有证明需恢复缓存的活跃写入，暂不造替代表。'}
            ],
            'securityFix': 'NearbyTalkApi分组修改/删除/内容读取/添加/移除已补id+当前uid归属查询，写条件再限uid；空分组在SQL前返回空列表；专门测试及真实联机验收结果分别取实际日志/模块验收，不由DDL推断通过。'
        },
        'unsafeStripPrefixCollisions': [{'candidate': key, 'sources': sorted(value)} for key, value in sorted(stripped.items()) if len(value) > 1],
        'codeCoverage': {'mappedTableCount': len(models), 'entityClassCount': sum(map(len, models.values())), 'sqlReferencedTableCount': len(references),
                         'productionMissingModelTables': [{'table': name, 'classes': [item['class'] for item in models[name]]} for name in sorted(set(models) - set(prod_tables))],
                         'productionMissingSqlTables': [{'table': name, 'hasNewTargetDdl': name in target_tables, 'references': references[name]} for name in sorted(set(references) - set(prod_tables))],
                         'modelMissingColumns': missing_fields, 'mapperResultMapMissingColumns': mapper_missing, 'fieldTypeRisks': type_risks},
        'decisionsRequired': [
            '用户已授权在当前若依库建表；主已核实目标为本机既有MySQL8.0.46/ry-vue，248表且无w_*/m_*/mixun_*/mx_冲突，本脚本不连接或修改数据库。',
            '采用显式mixun.database.source=ruoyi复用既有dynamicDataSource，schema须核对为ry-vue；新授权覆盖以前独立业务库约束，但不应静默放开configured旧guard或新起pool/库。',
            '优先保留原w_*/m_*业务表名、ID与关系，不全面改前缀。若个别表名确需变更，必须同时覆盖@TableName、Mapper XML、Java注解/拼接SQL、JDBC、索引外键、导入脚本和测试。',
            'sys_user/角色/菜单/部门/配置/任务等复用目标若依，源sys_*、qrtz_*、gen_*不整表导入。原sys_token是厂商访问令牌/应用凭据缓存，不是会员会话，不能以sys前缀直接覆盖或复用平台身份。',
            '旧会员w_user.uid与目标sys_user.user_id是不同身份；保留会员、群、消息、问答、订单主键和关系，不以整数相等自动关联管理员。历史creator/updater/dept引用需显式映射或保留来源语义。',
            '本报告不检查密码行值。必须私有汇总核对历史格式、当前BCrypt支持和字段长度；不输出哈希/密码、不将未知格式放行，必要重置按授权单独实施。旧会话/Provider/商户密钥不导入。',
            '生产与测试结构差异、模型缺表/缺列及Mapper字段需逐项定性后再形成DDL；不要为未使用的旧模型或真实支付配置猜造表、伪造默认业务数据。',
            '数据导入还须核对ID范围/重复/孤儿、资金单位与逐桶余额流水、充值状态和99模拟隔离、字符串主键精度、软删除/状态含义、媒体URL与文件归属；COUNT相等不足以证明功能完整。',
            '字符集/排序规则修改前核对唯一键冲突、大小写、Emoji和内容长度；金额字段用确定性精度，时间字段明确时区和精度。',
            '真实个人资料、身份证、手机号和支付账户不进入报告/仓库。数据迁移必须在已批准目标私有执行并按关联流程核对，最终后台/小程序逐功能业务验收另记。'
        ],
        'limitations': ['SQL备份不是当前运行库事实；目标上下文来自主会话已核实摘要，本脚本未读取目标数据库。', 'Java继承与字段为静态解析候选，需人工核实非持久字段/别名；动态SQL列/反射表名不能仅靠正则判定完整。', 'INSERT语句数不等于行数，未据此推断数据量或原密码格式。']
    }
    write_json(EVIDENCE / '数据库迁移/结构分析.json', report)
    print(json.dumps({'productionTables': len(prod_tables), 'testTables': len(test_tables), 'differentTables': len(differences),
                      'mappedTables': len(models), 'missingModelTables': len(set(models) - set(prod_tables)), 'missingColumns': len(missing_fields),
                      'report': '文档/项目/密询社交项目/证据/数据库迁移/结构分析.json'}, ensure_ascii=False))


if __name__ == '__main__':
    main()
