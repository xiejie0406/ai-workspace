"""迁入配套组件源码；只读来源，使用来源保全共用脱敏器。"""
from pathlib import Path
import hashlib
import importlib.util
import json

ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(r"D:\编程导航项目\00AI超级智能体\yu-ai-agent")
spec = importlib.util.spec_from_file_location("knowflow_sources", Path(__file__).with_name("preserve_sources.py"))
sanitizer = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sanitizer)
DESTINATIONS = {
    "yu-ai-agent-desktop": "frontend/desktop/knowflow-desktop",
    "yu-price-compare-desktop": "frontend/desktop/knowflow-price-compare",
    "yu-image-search-mcp-server": "ruoyi-backend/knowflow-image-search-mcp",
    "scripts": "scripts/knowflow/legacy",
}
SKIP_PARTS = {"node_modules", "target", "dist", "dist-app", "out", "release", ".git", ".idea", ".vscode", "tmp", "logs", "__pycache__", "input", "output"}
SKIP_EXT = {".jar", ".exe", ".dll", ".lnk", ".rar", ".zip", ".log", ".class", ".pyc"}


def digest(data):
    return hashlib.sha256(data).hexdigest()


def main():
    entries = []
    for folder, destination in DESTINATIONS.items():
        source = SOURCE / folder
        for path in sorted(source.rglob("*")):
            if not path.is_file() or path.is_symlink():
                continue
            rel = path.relative_to(source)
            if any(part in SKIP_PARTS for part in rel.parts) or path.suffix.lower() in SKIP_EXT:
                continue
            data = path.read_bytes()
            sanitized, redactions = sanitizer.sanitize(rel.as_posix(), data)
            target = ROOT / destination / rel
            # 不重复导入覆盖已经实施的若依适配。
            if target.exists():
                raise RuntimeError(f"目标已存在，请通过映射核对而不是覆盖: {target.relative_to(ROOT)}")
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(sanitized)
            entries.append({"source": path.relative_to(SOURCE).as_posix(), "target": target.relative_to(ROOT).as_posix(), "sourceSha256": digest(data), "importSha256": digest(sanitized), "redactions": redactions})
    evidence = ROOT / "文档/项目/KnowFlow企业智能体项目/证据/companion-mapping.json"
    evidence.parent.mkdir(parents=True, exist_ok=True)
    evidence.write_text(json.dumps({"entries": entries}, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({"copied": len(entries), "redactedFiles": sum(x["redactions"] > 0 for x in entries)}, ensure_ascii=False))


if __name__ == "__main__":
    main()
