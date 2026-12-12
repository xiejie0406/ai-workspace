"""KnowFlow 来源保全与只读复核；不导入或执行来源项目代码。"""
from __future__ import annotations

import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import zipfile

ROOT = Path(__file__).resolve().parents[2]
USER_ROOT = Path(r"D:\编程导航项目\00AI超级智能体")
CUSTOM = USER_ROOT / "yu-ai-agent"
LATEST = Path(r"C:\Users\admin\Downloads\yu-ai-agent-master.zip")
EVIDENCE = ROOT / "文档/项目/KnowFlow企业智能体项目/证据"
MANIFEST = EVIDENCE / "source-manifest.json"
TEXT_EXT = {".java", ".js", ".cjs", ".mjs", ".ts", ".vue", ".json", ".yaml", ".yml", ".xml", ".properties", ".md", ".txt", ".sql", ".py", ".ps1", ".bat", ".cmd", ".sh", ".html", ".css", ".scss", ".less", ".svg", ".csv", ".toml", ".ini", ".conf"}
SOURCE_EXT = {".java", ".js", ".cjs", ".mjs", ".ts", ".vue", ".py", ".ps1", ".bat", ".cmd", ".sh", ".sql", ".html", ".css", ".scss"}
HARD_EXCLUDE = {".git": "Git对象与索引，不是当前磁盘源码", "node_modules": "可由锁文件重建的第三方依赖", "target": "Maven编译或打包产物", "dist": "前端构建产物", "dist-app": "Electron构建产物", "out": "构建产物", "release": "安装包与分发产物", "releases": "安装包与分发产物", "win-unpacked": "Electron解包分发产物", "__pycache__": "Python字节码缓存", ".idea": "IDE本机会话状态", ".vscode": "编辑器本机状态", ".serena": "编辑器索引状态", ".codex-logs": "AI运行日志", "logs": "运行日志", ".cache": "运行或构建缓存", ".vite": "Vite缓存", "browser-profile": "浏览器用户状态", "chrome-profile": "浏览器用户状态", "user-data": "本机运行数据"}
TMP_NAMES = {"tmp", "tmp-knowflow-check", "input", "output"}
SECRET_KEY = r"(?:api[-_]?key|access[-_]?key(?:[-_]?id|[-_]?secret)?|secret(?:[-_]?key)?|password|passwd|authorization|refresh[-_]?token|access[-_]?token|[A-Z][A-Z0-9_]*(?:API_KEY|TOKEN|SECRET|PASSWORD))"
QUOTED_SECRET = re.compile(r'(?P<prefix>(?:["\']?' + SECRET_KEY + r'["\']?)\s*(?:[:=]|\()\s*)(?P<quote>["\'])(?P<value>[^"\'\r\n]{1,600})(?P=quote)', re.I)
YAML_SECRET = re.compile(r'(?m)^(?P<prefix>\s*(?:-\s*)?' + SECRET_KEY + r'\s*:\s*)(?P<value>[^\r\n#]+)', re.I)
JAVA_SECRET = re.compile(r'(?P<prefix>(?:String\s+[\w]*(?:apiKey|api_key|password|passwd|secret|token)[\w]*\s*=\s*|\.(?:apiKey|setApiKey|password|setPassword|accessKeySecret)\s*\(\s*))(?P<quote>")(?P<value>[^"\r\n]+)"', re.I)
TOKEN = re.compile(r'\b(?:sk-[A-Za-z0-9_-]{12,}|sk_[A-Za-z0-9_-]{16,}|AKID[A-Za-z0-9]{16,}|LTAI[A-Za-z0-9]{16,})\b')
JWT = re.compile(r'\beyJ[A-Za-z0-9_-]{12,}\.[A-Za-z0-9_-]{12,}\.[A-Za-z0-9_-]{12,}\b')


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def file_sha(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def text_bytes(path: str, data: bytes) -> tuple[str | None, str | None]:
    suffix = Path(path).suffix.lower()
    if suffix not in TEXT_EXT and Path(path).name not in {"Dockerfile", "mvnw", ".gitignore", ".gitattributes"} and not Path(path).name.startswith(".env"):
        return None, None
    for encoding in ("utf-8", "gb18030"):
        try:
            value = data.decode(encoding)
            if "\0" in value:
                return None, None
            return value, encoding
        except UnicodeDecodeError:
            pass
    return None, None


def literal(value: str) -> bool:
    val = value.strip().strip('"\'')
    return bool(val and not val.startswith(("${", "#{", "<", "REDACTED")) and val.lower() not in {"null", "none", "true", "false", "changeme", "your-api-key", "your_api_key", "your_key", "api_key", "token", "password", "secret", ""} and not any(x in val for x in ("process.env.", "System.getenv", "config.get", "getProperty(", "String", "Bearer ")))


def sanitize(path: str, data: bytes) -> tuple[bytes, int]:
    value, encoding = text_bytes(path, data)
    if value is None:
        return data, 0
    count = 0

    def replace(match: re.Match) -> str:
        nonlocal count
        val = match.group("value")
        if not literal(val):
            return match.group(0)
        # JSON schema/DTO declarations are not credentials. Only quoted literal
        # assignments or scalar YAML values are replaced, never identifiers.
        count += 1
        if "quote" in match.re.groupindex:
            q = match.group("quote")
            return match.group("prefix") + q + "REDACTED_KNOWFLOW_SOURCE" + q
        return match.group("prefix") + "${KNOWFLOW_REDACTED_SECRET:}"

    value = QUOTED_SECRET.sub(replace, value)
    if Path(path).suffix.lower() in {".yml", ".yaml"}:
        value = YAML_SECRET.sub(replace, value)
    value = JAVA_SECRET.sub(replace, value)
    for pattern in (TOKEN, JWT):
        value, changes = pattern.subn("REDACTED_KNOWFLOW_SOURCE", value)
        count += changes
    # Preserve URL structure while removing embedded user:password credentials.
    value, changes = re.subn(r"(://[^\s/:@]+:)[^\s/@]+(@)", r"\1REDACTED_KNOWFLOW_SOURCE\2", value)
    count += changes
    return (value.encode(encoding) if count else data), count


def classification(relative: str) -> tuple[bool, str]:
    parts = PurePosixPath(relative).parts
    if any("browser-profile" in part.lower() or "chrome-profile" in part.lower() for part in parts):
        return False, "真实浏览器profile、扩展与用户状态，不属于本项目源码"
    for part in parts:
        if part.lower() in HARD_EXCLUDE:
            return False, HARD_EXCLUDE[part.lower()]
    path = PurePosixPath(relative)
    if path.suffix.lower() in {".log", ".pyc", ".class", ".jar", ".exe", ".dll", ".pak", ".asar", ".dmp", ".pdb"}:
        return False, "运行日志、字节码或可重建二进制分发文件"
    if "scripts" in parts and any(p.lower() in {"input", "output"} for p in parts):
        return False, "脚本实际业务运行输入输出；即使是HTML或脚本扩展名也不作为源码迁入"
    if any(p.lower() in TMP_NAMES or p.lower().startswith("tmp-") for p in parts[:-1]):
        if path.suffix.lower() in SOURCE_EXT:
            return True, "临时目录内独有脚本/源码保全；不作为默认运行入口"
        return False, "临时运行数据或中间输出；源码扩展文件另行保全"
    if path.suffix.lower() in {".db", ".sqlite", ".sqlite3", ".rdb", ".kryo", ".dump"}:
        return False, "本机业务/会话运行数据，不属于源码"
    return True, "源码、测试、资源、说明或构建输入"


def safe_target(base: Path, relative: str) -> Path:
    part = PurePosixPath(relative)
    if part.is_absolute() or any(p in {"..", ""} or ":" in p for p in part.parts):
        raise ValueError("unsafe archive/source path")
    target = base.joinpath(*part.parts)
    if not target.resolve().is_relative_to(base.resolve()):
        raise ValueError("target escapes source destination")
    return target


def write_json(path: Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def preserve(resume_partial: bool = False) -> None:
    if MANIFEST.exists():
        raise SystemExit("Manifest already exists. Use check; do not overwrite source baseline.")
    rows: list[dict] = []
    bases = {"custom": ROOT / "参考项目/KnowFlow-用户改版", "latest": ROOT / "参考项目/yu-ai-agent-最新版"}
    for source_id, source_root, supplemental in (("custom", CUSTOM, False), ("supplement", USER_ROOT, True)):
        for directory, dirs, files in os.walk(source_root, followlinks=False):
            dirs.sort()
            if supplemental and Path(directory) == source_root:
                dirs[:] = [d for d in dirs if d != "yu-ai-agent"]
            for name in sorted(files):
                src = Path(directory) / name
                rel = src.relative_to(source_root).as_posix()
                dest_rel = "工作区补充/" + rel if supplemental else rel
                include, reason = classification(rel)
                row = {"source": source_id, "path": rel, "size": src.stat().st_size, "source_sha256": file_sha(src) if include else None, "action": "preserved" if include else "excluded", "reason": reason}
                if not include:
                    row["hash_not_computed_reason"] = "已排除的依赖/产物/运行数据仅列路径和大小；非迁移源码，不耗时读取缓存内容"
                if include:
                    data = src.read_bytes()
                    if sha(data) != row["source_sha256"]:
                        raise RuntimeError("Source changed while reading: " + rel)
                    copied, redactions = sanitize(rel, data)
                    target = safe_target(bases["custom"], dest_rel)
                    if target.exists() and not resume_partial:
                        raise RuntimeError("Refusing to overwrite existing target: " + str(target))
                    target.parent.mkdir(parents=True, exist_ok=True)
                    target.write_bytes(copied)
                    row.update(target=target.relative_to(ROOT).as_posix(), target_sha256=sha(copied), redactions=redactions)
                    if redactions:
                        row["action"] = "sanitized"
                        row["reason"] += "；配置/示例/源码字面凭据脱敏"
                rows.append(row)
    with zipfile.ZipFile(LATEST) as archive:
        for item in sorted(archive.infolist(), key=lambda x: x.filename):
            if item.is_dir():
                continue
            parts = PurePosixPath(item.filename).parts
            if not parts or parts[0] != "yu-ai-agent-master":
                raise RuntimeError("Unexpected archive root")
            rel = PurePosixPath(*parts[1:]).as_posix()
            # Validate the full path before reading, including excluded files.
            target = safe_target(bases["latest"], rel)
            if (item.external_attr >> 16) & 0o170000 == 0o120000:
                raise RuntimeError("Archive symbolic links are not permitted")
            data = archive.read(item)
            include, reason = classification(rel)
            row = {"source": "latest", "path": rel, "size": len(data), "source_sha256": sha(data), "action": "preserved" if include else "excluded", "reason": reason}
            if include:
                copied, redactions = sanitize(rel, data)
                if target.exists() and not resume_partial:
                    raise RuntimeError("Refusing to overwrite archive target")
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(copied)
                row.update(target=target.relative_to(ROOT).as_posix(), target_sha256=sha(copied), redactions=redactions)
                if redactions:
                    row["action"] = "sanitized"
                    row["reason"] += "；配置/示例/源码字面凭据脱敏"
            rows.append(row)
    manifest = {"version": 1, "date": "2026-12-06", "policy": "Current disk includes untracked changes. No Git writes, execution, DB calls or external model calls. Preserved sources individually hashed; excluded cache/artifact/runtime files individually listed with size and reason, not content-hashed.", "source_roots": {"custom": str(CUSTOM), "supplement": str(USER_ROOT), "latest": str(LATEST)}, "archive_sha256": file_sha(LATEST), "rows": rows}
    write_json(MANIFEST, manifest)
    diff_sources(manifest)
    print(json.dumps({"files": len(rows), "actions": dict(Counter(r["action"] for r in rows)), "redacted_files": sum(bool(r.get("redactions")) for r in rows)}, ensure_ascii=False))


def diff_sources(manifest: dict) -> None:
    custom = {r["path"]: r for r in manifest["rows"] if r["source"] == "custom" and r["action"] != "excluded"}
    latest = {r["path"]: r for r in manifest["rows"] if r["source"] == "latest" and r["action"] != "excluded"}
    rows = []
    for name in sorted(custom.keys() | latest.keys()):
        c, n = custom.get(name), latest.get(name)
        status = "custom_only" if n is None else "latest_only" if c is None else "identical" if c["source_sha256"] == n["source_sha256"] else "different"
        row = {"path": name, "status": status, "custom_target": c.get("target") if c else None, "latest_target": n.get("target") if n else None, "custom_source_sha256": c.get("source_sha256") if c else None, "latest_source_sha256": n.get("source_sha256") if n else None}
        if c and n:
            ct, _ = text_bytes(name, (ROOT / c["target"]).read_bytes())
            nt, _ = text_bytes(name, (ROOT / n["target"]).read_bytes())
            if ct is not None and nt is not None:
                ct = ct.replace("\r\n", "\n").lstrip("\ufeff")
                nt = nt.replace("\r\n", "\n").lstrip("\ufeff")
                row["normalized_preserved_text_equal"] = ct == nt
                if name.endswith(".java"):
                    token = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\r\n]*|/\*.*?\*/|\s+|.', re.S)
                    def tokens(value: str) -> list[str]:
                        return [m.group() for m in token.finditer(value) if not (m.group().isspace() or m.group().startswith(("//", "/*")))]
                    row["java_preserved_tokens_equal"] = tokens(ct) == tokens(nt)
        rows.append(row)
    write_json(EVIDENCE / "source-differences.json", {"date": "2026-12-06", "summary": dict(Counter(r["status"] for r in rows)), "rows": rows})


def check() -> None:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    failures = []
    rows = [row for row in manifest["rows"] if row["action"] != "excluded"]
    def verify(row: dict) -> dict | None:
        target = ROOT / row["target"]
        if not target.is_file() or file_sha(target) != row["target_sha256"]:
            return {"source": row["source"], "path": row["path"], "target": row["target"], "reason": "missing_or_changed"}
        return None
    with ThreadPoolExecutor(max_workers=8) as executor:
        failures = [item for item in executor.map(verify, rows) if item is not None]
    print(json.dumps({"checked": len(rows), "failures": failures}, ensure_ascii=False, indent=2))
    raise SystemExit(1 if failures else 0)


def check_origin() -> None:
    """对照当前原目录再查新增/删除/修改；不复制、不覆盖基线，不读取排除的业务数据。"""
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    expected = {(r["source"], r["path"]): r for r in manifest["rows"]
                if r["source"] in {"custom", "supplement"} and r["action"] != "excluded"}
    originals = []
    missing_roots = []
    unsafe_paths = []
    for source_id in ("custom", "supplement"):
        source_root = Path(manifest["source_roots"][source_id])
        if not source_root.is_dir():
            missing_roots.append(source_id)
            continue
        for directory, dirs, files in os.walk(source_root, followlinks=False):
            dirs[:] = sorted(d for d in dirs if d.lower() not in HARD_EXCLUDE)
            if source_id == "supplement" and Path(directory) == source_root:
                dirs[:] = [d for d in dirs if d != "yu-ai-agent"]
            for name in sorted(files):
                file = Path(directory) / name
                relative = file.relative_to(source_root).as_posix()
                if not classification(relative)[0]:
                    continue
                if file.is_symlink() or not file.resolve().is_relative_to(source_root.resolve()):
                    unsafe_paths.append({"source": source_id, "path": relative})
                    continue
                originals.append((source_id, relative, file))
    def digest(item):
        source_id, relative, file = item
        return (source_id, relative), file_sha(file)
    with ThreadPoolExecutor(max_workers=8) as executor:
        actual = dict(executor.map(digest, originals))
    added = [{"source": s, "path": p} for s, p in sorted(actual.keys() - expected.keys())]
    missing = [{"source": s, "path": p} for s, p in sorted(expected.keys() - actual.keys())]
    changed = [{"source": s, "path": p, "expected_sha256": expected[(s, p)]["source_sha256"],
                "actual_sha256": actual[(s, p)]} for s, p in sorted(actual.keys() & expected.keys())
               if actual[(s, p)] != expected[(s, p)]["source_sha256"]]
    archive = Path(manifest["source_roots"]["latest"])
    archive_matches = archive.is_file() and file_sha(archive) == manifest["archive_sha256"]
    report = {"date": "2026-12-06", "scope": "再次只读对照当前原目录及原ZIP；不执行业务，不覆盖已保全基线",
              "filesystem_included_checked": len(actual), "filesystem_expected": len(expected),
              "latest_archive_matches": archive_matches, "missing_roots": missing_roots,
              "added": added, "missing": missing, "changed": changed, "unsafe_paths": unsafe_paths}
    report["passed"] = not any((missing_roots, added, missing, changed, unsafe_paths)) and archive_matches
    write_json(EVIDENCE / "source-origin-recheck.json", report)
    print(json.dumps(report, ensure_ascii=False, indent=2))
    raise SystemExit(0 if report["passed"] else 1)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=("import", "check", "check-origin"))
    parser.add_argument("--resume-partial", action="store_true", help="仅重建尚未形成manifest的本任务来源基线；不会修改来源")
    args = parser.parse_args()
    if args.mode == "import":
        preserve(args.resume_partial)
    elif args.mode == "check-origin":
        check_origin()
    else:
        check()
