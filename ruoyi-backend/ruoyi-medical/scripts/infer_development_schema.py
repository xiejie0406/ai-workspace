"""只读解析医疗 Java/Mapper，生成带确认护栏的开发结构草案；无数据库连接或执行能力。"""
from pathlib import Path
import hashlib
import json
import re

MODULE = Path(__file__).resolve().parents[1]
ROOT = MODULE.parents[1]
JAVA = MODULE / 'src/main/java/com/ruoyi/medical/legacy'
OUT = MODULE / 'src/main/resources/db/manual'

def snake(value):
    return re.sub(r'([a-z0-9])([A-Z])', r'\1_\2', value).lower()

def source(file, line=None):
    result = {'file': file.relative_to(ROOT).as_posix(), 'sha256': hashlib.sha256(file.read_bytes()).hexdigest()}
    if line:
        result['line'] = line
    return result

def uncomment(text):
    text = re.sub(r'/\*.*?\*/', lambda m: ''.join('\n' if c == '\n' else ' ' for c in m[0]), text, flags=re.S)
    return re.sub(r'//[^\n]*', '', text)

def fields(file):
    text = uncomment(file.read_text(encoding='utf-8-sig'))
    pending = []
    result = {}
    for line_number, raw in enumerate(text.splitlines(), 1):
        line = raw.strip()
        if not line:
            continue
        if line.startswith('@'):
            pending.append(line)
            continue
        field = re.match(r'private\s+(?!static\b)([\w<>?, ]+)\s+(\w+)\s*(?:=[^;]*)?;', line)
        if field:
            java_type, name = field.groups()
            annotations = '\n'.join(pending)
            if not re.search(r'@TableField\([^)]*exist\s*=\s*false', annotations):
                explicit = re.search(r'@Table(?:Id|Field)\(\s*(?:value\s*=\s*)?"([^"]+)"', annotations)
                pattern = re.search(r'@JsonFormat\([^)]*pattern\s*=\s*"([^"]+)"', annotations)
                result[name] = {
                    'property': name, 'column': explicit[1] if explicit else snake(name),
                    'javaType': java_type.strip(), 'primaryKeyAnnotated': '@TableId' in annotations,
                    'autoIncrement': '@TableId' in annotations and 'IdType.AUTO' in annotations,
                    'logicalDelete': '@TableLogic' in annotations,
                    'jsonDatePattern': pattern[1] if pattern else None,
                    'source': source(file, line_number), 'annotations': pending.copy(),
                }
            pending = []
        else:
            pending = []
    return result

def sql_type(field):
    java = field['javaType']
    simple = java.split('.')[-1]
    scalar = {'Long': 'BIGINT', 'long': 'BIGINT', 'Integer': 'INT', 'int': 'INT',
              'Double': 'DOUBLE', 'double': 'DOUBLE', 'Float': 'FLOAT', 'float': 'FLOAT',
              'Boolean': 'TINYINT', 'boolean': 'TINYINT', 'LocalDate': 'DATE',
              'LocalDateTime': 'DATETIME', 'String': 'LONGTEXT', 'BigDecimal': 'DECIMAL(38,18)'}
    if simple == 'Date':
        return 'DATE' if field['jsonDatePattern'] == 'yyyy-MM-dd' else 'DATETIME'
    if simple not in scalar:
        raise ValueError(f'未识别类型，禁止静默猜测: {java} ({field["source"]})')
    return scalar[simple]

base = fields(JAVA / 'model/base/BaseEntity.java')
tables = []
entities = {}
for folder in [JAVA / 'medical/entity', JAVA / 'uniapp/entity']:
    for file in sorted(folder.glob('*.java')):
        text = file.read_text(encoding='utf-8-sig')
        declaration = re.search(r'public class (\w+)([^\{]*)\{', text)
        if not declaration:
            continue
        name, inheritance = declaration.groups()
        mapper_exists = any((JAVA / p / 'mapper' / (name + 'Mapper.java')).exists() for p in ['medical', 'uniapp'])
        if not mapper_exists:
            continue
        table_annotation = re.search(r'@TableName\("([^"]+)"\)', text)
        table_name = table_annotation[1] if table_annotation else snake(name)
        merged = dict(base) if re.search(r'extends\s+BaseEntity\b', inheritance) else {}
        merged.update(fields(file))
        annotated = [f for f in merged.values() if f['primaryKeyAnnotated']]
        primary = annotated[0] if len(annotated) == 1 else merged.get('id') if not annotated else None
        if primary is None:
            raise ValueError(f'主键推导有歧义: {name}')
        columns = []
        for field in merged.values():
            field = dict(field)
            field['primaryKey'] = field['property'] == primary['property']
            field['sqlType'] = sql_type(field)
            if table_name == 'xinguan' and field['column'] in ('phone', 'id_card'):
                field['sqlType'] = 'VARCHAR(32)' if field['column'] == 'phone' else 'VARCHAR(64)'
                field['compatibilityDecision'] = '本轮批准修复：标识文本保存；原Long/BIGINT会丢失前导零；长度是开发兼容约束，不是原schema恢复。'
            field['nullable'] = not field['primaryKey'] and not field['logicalDelete']
            field['nullabilityVerifiedFromOriginalDatabase'] = False
            columns.append(field)
        table = {'table': table_name, 'entity': name,
                 'entityClass': 'com.ruoyi.medical.legacy.' + ('medical' if 'medical/entity' in file.as_posix() else 'uniapp') + '.entity.' + name,
                 'source': source(file), 'columns': columns, 'xmlSources': [], 'xmlUnresolvedColumns': []}
        tables.append(table)
        entities[name] = table

for file in sorted((MODULE / 'src/main/resources/medical-legacy/mapper').glob('*.xml')):
    table = entities.get(file.stem.removesuffix('Mapper'))
    if table is None:
        continue
    text = re.sub(r'<!--.*?-->', '', file.read_text(encoding='utf-8-sig'), flags=re.S)
    table['xmlSources'].append(source(file))
    columns = {f['column'].lower() for f in table['columns']}
    for block in re.findall(r'<sql\s+id="columns"[^>]*>(.*?)</sql>', text, flags=re.S):
        for token in block.split(','):
            token = token.strip().strip('`')
            if re.fullmatch(r'\w+', token) and token.lower() not in columns:
                table['xmlUnresolvedColumns'].append({'column': token, 'source': source(file), 'reason': 'XML列清单出现但实体未声明；类型未知，未擅自补列'})

tables.sort(key=lambda row: row['table'])
if len(tables) != 21:
    raise ValueError(f'预期21个原业务实体，实际{len(tables)}，请复核范围')

metadata = {
    'artifactKind': 'source-derived-development-schema', 'originalDatabaseSchemaVerified': False,
    'historicalDataRestored': False, 'databaseExecutionPerformed': False,
    'intendedExistingDatabaseName': 'medical-test-v1',
    'guard': {'confirmationSessionVariable': 'medical_development_schema_confirm', 'confirmationValue': 'SOURCE_DERIVED_SYNTHETIC_ONLY', 'requiresSelectedOriginalDatabaseName': True},
    'typeDecisions': [
        '字段/主键/列名以@TableName/@TableId/@TableField和BaseEntity继承优先；未标注id按MyBatis-Plus约定识别，未擅加AUTO_INCREMENT。',
        'Long/Integer/Double等映射为对应MySQL基础类型；这不是原库类型核验。',
        '除已批准xinguan.phone VARCHAR(32)/id_card VARCHAR(64)标识修复外，String无长度信息，开发结构统一LONGTEXT以免伪造原VARCHAR长度；原长度、索引、唯一约束仍未知。',
        'BigDecimal开发结构选DECIMAL(38,18)，原精度未知；Double金额仍按源码DOUBLE，不借迁移暗改金额模型。',
        'java.util.Date在JsonFormat为yyyy-MM-dd时开发结构选DATE，否则DATETIME；格式并不能证明原库列类型。',
        '除主键和@TableLogic列外开发结构允许NULL；原NOT NULL/默认值未核实，不能视作恢复原约束。',
        '@TableLogic默认0/1沿当前MP机制，仅推导is_deleted DEFAULT 0；不新增外键、业务唯一键、索引或真实样本。',
    ],
    'additionalManualBindingScript': 'medical-user-link.sql（新增平台身份映射，不属于原21业务表）',
    'tables': tables,
}

lines = [
    '-- 智慧医疗：仅由源码推导的开发结构草案，不是原数据库备份，也不恢复历史数据。',
    '-- 只供用户批准后恢复原名开发库与合成测试；本文件不创建数据库、不切库、不删表、不写业务记录。',
    '-- 默认护栏：没有下列会话确认变量或当前数据库名不符时，每项仅SELECT提示，不执行建表。',
    '-- 请先单独审查 medical-development-schema.metadata.json 中的类型/空值/索引歧义。',
    '-- 审批后由操作者另行选择已有原名数据库 medical-test-v1，并在同一会话显式设置：',
    "-- SET @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY';",
    '-- 本文件绝不会自动设置该确认值。绑定表请另审查 medical-user-link.sql。',
    '',
]
for table in tables:
    definitions = []
    for field in table['columns']:
        definition = f"  `{field['column']}` {field['sqlType']}"
        definition += ' NOT NULL' if not field['nullable'] else ' NULL'
        if field['primaryKey'] and field['autoIncrement']:
            definition += ' AUTO_INCREMENT'
        if field['logicalDelete']:
            definition += ' DEFAULT 0'
        definitions.append(definition)
    key = next(f for f in table['columns'] if f['primaryKey'])
    definitions.append(f"  PRIMARY KEY (`{key['column']}`)")
    ddl = f"CREATE TABLE IF NOT EXISTS `{table['table']}` (\n" + ',\n'.join(definitions) + '\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci'
    escaped = ddl.replace("'", "''")
    lines += [f"-- {table['table']} ← {table['source']['file']}",
        'SET @medical_development_ddl = IF(',
        "  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),",
        f"  '{escaped}',",
        f"  'SELECT ''未获源码开发结构确认或当前数据库不符：{table['table']} 未执行建表'' AS medical_schema_guard_notice'", 
        ');', 'PREPARE medical_development_statement FROM @medical_development_ddl;',
        'EXECUTE medical_development_statement;', 'DEALLOCATE PREPARE medical_development_statement;', '']

OUT.mkdir(parents=True, exist_ok=True)
(OUT / 'medical-development-schema.sql').write_text('\n'.join(lines), encoding='utf-8')
(OUT / 'medical-development-schema.metadata.json').write_text(json.dumps(metadata, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print(json.dumps({'tables': len(tables), 'columns': sum(len(t['columns']) for t in tables), 'unresolvedXmlColumns': sum(len(t['xmlUnresolvedColumns']) for t in tables), 'executedDatabaseOperations': 0}, ensure_ascii=False))
