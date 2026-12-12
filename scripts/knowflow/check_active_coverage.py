"""汇总来源到活跃工程映射；只读源码和目标，仅更新本项目机器核对报告。"""
from __future__ import annotations

from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
EVIDENCE = ROOT / "文档/项目/KnowFlow企业智能体项目/证据"


def load(name: str, default):
    path = EVIDENCE / name
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default


def relative(value: str, prefix: str = "") -> str:
    normalized = value.replace("\\", "/")
    prefix = prefix.replace("\\", "/").rstrip("/")
    if prefix and normalized.lower().startswith(prefix.lower() + "/"):
        return normalized[len(prefix) + 1:]
    return normalized


def main() -> None:
    manifest = load("source-manifest.json", {})
    if not manifest:
        raise SystemExit("source manifest missing")
    index = {}
    custom_root = manifest["source_roots"]["custom"]
    for item in load("backend-mapping.json", []):
        index[("custom", relative(item["source"], custom_root))] = {"target": item.get("target"), "decision": item.get("reason") or item.get("action"), "replacement": item.get("action") == "replaced", "owner": "backend"}
    frontend = load("frontend-mapping.json", {})
    for item in frontend.get("files", []):
        index[("custom", "yu-ai-agent-frontend/" + item["source"])] = {"target": item.get("target"), "decision": item.get("decision"), "owner": "frontend"}
    for item in frontend.get("infrastructureReplacements", []):
        index[("custom", "yu-ai-agent-frontend/" + item["source"])] = {"target": item.get("target"), "decision": item.get("decision"), "replacement": True, "owner": "frontend"}
    for item in load("companion-mapping.json", {}).get("entries", []):
        source_root = item.get("sourceRoot", "custom")
        if source_root not in manifest["source_roots"]:
            raise ValueError("Unknown companion sourceRoot: " + source_root)
        index[(source_root, relative(item["source"], manifest["source_roots"][source_root]))] = {"target": item.get("target"), "decision": item.get("decision") or "配套源码迁入", "owner": "companion"}

    rows = []
    for source in manifest["rows"]:
        if source["action"] == "excluded":
            continue
        row = {"source": source["source"], "path": source["path"], "reference": source["target"], "source_sha256": source["source_sha256"]}
        item = index.get((source["source"], source["path"]))
        if item is None and source["source"] == "latest":
            item = index.get(("custom", source["path"]))
        if item:
            row.update(item)
            row["coverage"] = "platform_replaced" if item.get("replacement") else "active"
            if source["source"] == "latest":
                row["merge_basis"] = "按相同相对路径的合并主干实现与功能决定对应；不代表逐方法逻辑已验收"
        elif source["source"] == "latest" and source["path"].endswith("/OllamaAiInvoke.java"):
            row.update(target="ruoyi-backend/ruoyi-knowflow/" + source["path"], coverage="active", decision="最新版独有示例代码补入活跃模块")
        elif source["path"].startswith(("src/main/", "src/test/", "medical_backup/", "yu-ai-agent-frontend/src/", "yu-ai-agent-frontend/public/")):
            row.update(coverage="unmapped_functional_source", decision="来源已保全，但活跃去向需要补齐映射，不能宣称完整接入")
        else:
            row.update(coverage="source_only_support", decision="构建来源、说明/资产或历史辅助脚本在只读来源保留；不作为第二套活跃运行入口")
        if row.get("target"):
            value = Path(row["target"])
            if not value.is_absolute():
                value = ROOT / value
            if not value.resolve().is_relative_to(ROOT.resolve()):
                row.update(coverage="invalid_mapping_target", target_exists=False, decision="映射目标位于本工作区外，未读取")
                rows.append(row)
                continue
            row["target"] = relative(str(value), str(ROOT))
            row["target_exists"] = value.is_file()
            if not row["target_exists"]:
                row["coverage"] = "target_missing"
        rows.append(row)

    def target_hash(row: dict) -> tuple[int, str] | None:
        if row.get("target_exists"):
            path = ROOT / row["target"]
            return id(row), hashlib.sha256(path.read_bytes()).hexdigest()
        return None

    with ThreadPoolExecutor(max_workers=8) as pool:
        hashes = dict(item for item in pool.map(target_hash, rows) if item is not None)
    for row in rows:
        if id(row) in hashes:
            row["target_sha256"] = hashes[id(row)]
    report = {"date": "2026-12-06", "scope": "代码文件去向和存在/内容哈希检查，不代表业务逻辑通过", "manifest_sha256": hashlib.sha256((EVIDENCE / "source-manifest.json").read_bytes()).hexdigest(), "summary": dict(Counter(row["coverage"] for row in rows)), "unique_active_target_count": len({row["target"] for row in rows if row["coverage"] == "active" and row.get("target_exists")}), "counting_note": "summary按来源文件计数；多个来源可指向同一活跃文件，unique_active_target_count才是去重后的活跃目标文件数，不是业务功能数", "rows": rows}
    (EVIDENCE / "source-active-coverage.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report["summary"], ensure_ascii=False))
    raise SystemExit(1 if any(row["coverage"] in {"unmapped_functional_source", "target_missing", "invalid_mapping_target"} for row in rows) else 0)


if __name__ == "__main__":
    main()
