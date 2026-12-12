"""从参考SQL读取原辅助提示模板；只生成源码/显式SQL，不连接或初始化数据库。"""
from pathlib import Path
import hashlib
import json
import re

module = Path(__file__).resolve().parents[1]
workspace = module.parents[1]
source = workspace / "参考项目/PaiFlow-main/docker/PaiFlow/mysql/schema.sql"


def tuples(text):
    i = 0
    escapes = {"0": "\0", "b": "\b", "n": "\n", "r": "\r", "t": "\t", "Z": "\x1a"}
    while i < len(text):
        while i < len(text) and text[i] in " ,;\r\n\t":
            i += 1
        if i >= len(text):
            return
        if text[i] != "(":
            raise ValueError("配置来源SQL元组格式无效")
        i += 1
        row = []
        while True:
            while text[i].isspace():
                i += 1
            if text[i] == "'":
                i += 1
                value = []
                while True:
                    char = text[i]
                    i += 1
                    if char == "\\":
                        char = text[i]
                        i += 1
                        value.append(escapes.get(char, char))
                    elif char == "'":
                        if i < len(text) and text[i] == "'":
                            i += 1
                            value.append("'")
                        else:
                            break
                    else:
                        value.append(char)
                row.append("".join(value))
            else:
                start = i
                while text[i] not in ",)":
                    i += 1
                raw = text[start:i].strip()
                row.append(None if raw.upper() == "NULL" else int(raw))
            while text[i].isspace():
                i += 1
            delimiter = text[i]
            i += 1
            if delimiter == ")":
                yield row
                break
            if delimiter != ",":
                raise ValueError("配置来源SQL字段格式无效")


records = []
for line in source.read_text(encoding="utf-8").splitlines():
    match = re.match(r"INSERT INTO `config_info` VALUES (.*);$", line)
    if not match:
        continue
    for row in tuples(match[1]):
        if len(row) != 9:
            raise ValueError("配置来源字段数量变化")
        if row[1] == "PROMPT" or (row[1] == "TEMPLATE" and row[2] in {"prompt-enhance", "next-question-advice"}):
            record = dict(zip(["id", "category", "code", "name", "value", "isValid", "remarks", "createTime", "updateTime"], row))
            record["sha256"] = hashlib.sha256(row[4].encode("utf-8")).hexdigest()
            records.append(record)

if not records or not any(row["category"] == "PROMPT" for row in records):
    raise ValueError("没有取得原辅助生成模板，不能生成空种子")
fixture = module / "src/test/resources/fixtures/original-prompt-assist.json"
fixture.parent.mkdir(parents=True, exist_ok=True)
fixture.write_text(json.dumps({"source": str(source.relative_to(workspace)).replace("\\", "/"), "records": records}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

ddl = """-- 原config_info的PROMPT内部模板与辅助请求→正式Run关联；不自动执行。
-- TEMPLATE的两项仍复用014公开配置唯一正文，不在本表复制。
CREATE TABLE paiflow_assist_template (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, legacy_source_id BIGINT NOT NULL,
 category VARCHAR(64) NOT NULL, code VARCHAR(128) NOT NULL, name VARCHAR(200) NOT NULL,
 template_text MEDIUMTEXT NOT NULL, source_sha256 CHAR(64) NOT NULL,
 revision BIGINT NOT NULL DEFAULT 0, enabled TINYINT NOT NULL DEFAULT 1,
 UNIQUE KEY uq_paiflow_assist_source(legacy_source_id),
 UNIQUE KEY uq_paiflow_assist_template(category,code,name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_assist_request (
 id VARCHAR(64) NOT NULL PRIMARY KEY, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 purpose VARCHAR(64) NOT NULL, request_key VARCHAR(128) NOT NULL, request_hash CHAR(64) NOT NULL,
 application_id VARCHAR(64) NOT NULL, application_revision BIGINT NOT NULL, workflow_version_id BIGINT NOT NULL,
 profile_hash CHAR(64) NOT NULL, prompt_hash CHAR(64) NOT NULL, run_id VARCHAR(64) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_assist_request(space_id,owner_user_id,purpose,request_key),
 UNIQUE KEY uq_paiflow_assist_run(run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 原公开模板值逐字保留。重跑不覆盖已有运维修订；冲突需先核对源ID与语义。
"""
def sql(value):
    return "CONVERT(0x" + value.encode("utf-8").hex() + " USING utf8mb4)" if value else "''"

for row in records:
    if row["category"] != "PROMPT":
        continue
    ddl += ("INSERT INTO paiflow_assist_template(legacy_source_id,category,code,name,template_text,source_sha256,enabled) SELECT "
            + str(row["id"]) + "," + ",".join(sql(row[key]) for key in ["category", "code", "name", "value", "sha256"])
            + "," + str(row["isValid"] or 0) + " WHERE NOT EXISTS (SELECT 1 FROM paiflow_assist_template WHERE legacy_source_id=" + str(row["id"])
            + " OR (category=" + sql(row["category"]) + " AND code=" + sql(row["code"]) + " AND name=" + sql(row["name"]) + "));\n")
(module / "sql/049-paiflow-prompt-assist.sql").write_text(ddl, encoding="utf-8")
print(json.dumps({"templates": [{"id": row["id"], "category": row["category"], "code": row["code"], "name": row["name"], "characters": len(row["value"])} for row in records]}, ensure_ascii=True))
