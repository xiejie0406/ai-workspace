"""医疗原工程保全与离线哈希核对；不执行工程脚本、不访问数据库。"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
from collections import Counter
from pathlib import Path

WORKSPACE = Path(__file__).resolve().parents[2]
REFERENCE = WORKSPACE / "参考项目/智慧医疗原始工程/medical-v1"
MANIFEST = WORKSPACE / "文档/项目/智慧医疗项目/证据/原始文件清单.json"
EXCLUDED_DIRS = {
    ".git": "Git历史，不属于业务源码；原目录未删除",
    "node_modules": "可由锁文件恢复的第三方依赖缓存",
    "target": "Maven编译输出",
    "dist": "前端构建输出；业务源码及锁文件另行保全",
    "unpackage": "HBuilderX构建输出",
    ".idea": "本机IDE配置",
    ".codex": "旧AI运行配置与会话缓存",
    ".hbuilderx": "本机HBuilderX配置",
    ".vscode": "本机编辑器配置",
    ".pytest_cache": "测试缓存",
    "__pycache__": "Python字节码缓存",
}
TEXT_SUFFIXES = {".java", ".js", ".ts", ".vue", ".json", ".yml", ".yaml", ".xml",
                 ".md", ".txt", ".properties", ".html", ".css", ".scss", ".sql", ".env"}
SECRET_NAME = r"(?:password|passwd|pwd|(?:[\w-]{0,40}[_-])?(?:access[_-]?key(?:id|secret)?|secret(?:key)?|private[_-]?key|api[_-]?key)|[\w-]{0,40}(?:Password|Secret|PrivateKey|ApiKey)|tokenSignKey|AMapKey|mapKey|securityJsCode)"
QUOTED = re.compile(r"(?i)(?P<head>[\"']?" + SECRET_NAME + r"[\"']?\s*[:=]\s*)(?P<q>[\"'])(?P<value>[^\"'\r\n]+)(?P=q)")
YAML_SECRET = re.compile(r"(?im)^(?P<head>\s*(?:password|passwd|access[-_]?key(?:[-_]?(?:id|secret))?|secret|secret[-_]?key|api[-_]?key|private[-_]?key)\s*:\s*)(?P<value>[^\s#\r\n][^#\r\n]*)")
PLACEHOLDER = "${MEDICAL_MIGRATION_SECRET}"


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def load_text(data: bytes) -> str | None:
    try:
        return data.decode("utf-8")
    except UnicodeDecodeError:
        return None


def genuine_literal(value: str) -> bool:
    value = value.strip()
    return len(value) >= 3 and not any(x in value for x in ("${", "process.env", "getStorage", "请输入", "REPLACE_", "request:", "Content-")) and value.lower() not in {"password", "passwd", "secret", "token", "authorization", "undefined", "null", "medicalpassword", "bcrypt", "bearer "}


def inventory(source: Path):
    kept, excluded = [], []
    for directory, dirs, names in os.walk(source, followlinks=False):
        current = Path(directory)
        for name in list(dirs):
            child = current / name
            if name in EXCLUDED_DIRS or child.is_symlink():
                excluded.append({"path": child.relative_to(source).as_posix(), "kind": "directory",
                                 "reason": EXCLUDED_DIRS.get(name, "符号链接不跨目录跟随")})
                dirs.remove(name)
        for name in sorted(names):
            file = current / name
            if file.is_symlink() or file.suffix in {".log", ".class", ".pyc"} or name in {".DS_Store", "Thumbs.db"}:
                excluded.append({"path": file.relative_to(source).as_posix(), "kind": "file", "reason": "运行日志/字节码/本机缓存或符号链接"})
            else:
                kept.append(file)
    return sorted(kept), excluded


def copy(source: Path, refresh: bool = False):
    previous = None
    if REFERENCE.exists() and not refresh:
        raise SystemExit("参考目标已存在；为保护已有文件拒绝覆盖，请使用 --verify")
    if refresh:
        previous = json.loads(MANIFEST.read_text("utf-8"))
        for row in previous["files"]:
            target = WORKSPACE / row["target"]
            if not target.is_file() or digest(target.read_bytes()) != row["targetSha256"]:
                raise SystemExit("已有保全文件被修改；拒绝刷新")
    files, excluded = inventory(source)
    texts, secrets = {}, set()
    for file in files:
        if file.suffix.lower() not in TEXT_SUFFIXES and not file.name.startswith(".env"):
            continue
        txt = load_text(file.read_bytes())
        if txt is None:
            continue
        texts[file] = txt
        relative = file.relative_to(source)
        # 不把第三方组件、依赖锁文件中的password字段类型/示例当真实凭据。
        scan_literals = file.name not in {"package-lock.json", "yarn.lock"} and not any(x in relative.parts for x in ("uni_modules", "uview-ui", "mock"))
        for pattern in ((QUOTED, YAML_SECRET) if scan_literals else ()):
            for match in pattern.finditer(txt):
                value = match.group("value").strip().strip("\"'")
                if genuine_literal(value):
                    secrets.add(value)
        # 高德URL中的key及RSA私钥/长令牌不得进入源码保全副本。
        for match in re.finditer(r"[?&](?:key|securityJsCode)=([A-Za-z0-9_-]{16,})", txt):
            secrets.add(match.group(1))
        for match in re.finditer(r"\bkey\s*[:=]\s*['\"]([A-Za-z0-9_-]{16,})['\"]", txt):
            secrets.add(match.group(1))
        for match in re.finditer(r"\b(?:LTAI[A-Za-z0-9]{12,}|MII[A-Za-z0-9+/=]{200,})", txt):
            secrets.add(match.group(0))
    entries = []
    for file in files:
        original = file.read_bytes()
        data = original
        replacements = 0
        if file in texts:
            txt = texts[file]
            vendor = any(x in file.relative_to(source).parts for x in ("uni_modules", "uview-ui")) or file.name.endswith('.min.js')
            for secret in sorted(secrets, key=len, reverse=True):
                if vendor and len(secret) < 16:
                    continue
                # 匹配完整凭据，避免把测试密码数字片段误删自GUID字符表/第三方算法。
                token = re.compile(r"(?<![A-Za-z0-9_])" + re.escape(secret) + r"(?![A-Za-z0-9_])")
                txt, count = token.subn(lambda _: PLACEHOLDER, txt)
                if count:
                    replacements += count
            # 原JWT示例签名串可能只是常见单词，不能作为全局替换词损坏业务/组件字段。
            def redact_signing_key(match):
                nonlocal replacements
                if "tokensignkey" in match.group("head").lower() and not match.group("value").startswith('${'):
                    replacements += 1
                    return match.group("head") + match.group("q") + PLACEHOLDER + match.group("q")
                return match.group(0)
            txt = QUOTED.sub(redact_signing_key, txt)
            txt, pem = re.subn(r"-----BEGIN [^-]*PRIVATE KEY-----[\s\S]*?-----END [^-]*PRIVATE KEY-----", "[已移除私钥；请使用受控配置]", txt)
            replacements += pem
            data = txt.encode("utf-8")
        relative = file.relative_to(source)
        target = REFERENCE / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
        entries.append({"source": relative.as_posix(), "sourceBytes": len(original), "sourceSha256": digest(original),
                        "target": target.relative_to(WORKSPACE).as_posix(), "targetBytes": len(data),
                        "targetSha256": digest(data), "status": "已脱敏" if data != original else "字节一致",
                        "redactions": replacements, "reason": "敏感字面量转占位；原文件保留在来源目录" if data != original else "源码/配置/资源/说明原样保全"})
    if previous:
        retained = {x["target"] for x in entries}
        for row in previous["files"]:
            if row["target"] not in retained:
                target = (WORKSPACE / row["target"]).resolve()
                if not target.is_relative_to(REFERENCE.resolve()):
                    raise SystemExit("旧目标越界")
                target.unlink()  # 仅清除前次本工具生成且已验哈希的构建文件，不递归删除目录。
    manifest = {"version": 1, "date": "2026-12-06", "sourceRoot": str(source),
                "referenceRoot": REFERENCE.relative_to(WORKSPACE).as_posix(), "files": entries, "excluded": excluded,
                "summary": {"files": len(entries), "sourceBytes": sum(x["sourceBytes"] for x in entries),
                            "byteIdentical": sum(x["status"] == "字节一致" for x in entries),
                            "sanitized": sum(x["status"] == "已脱敏" for x in entries),
                            "excludedEntries": len(excluded),
                            "groups": dict(Counter(x["source"].split("/")[0] for x in entries))}}
    MANIFEST.parent.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", "utf-8")
    print(json.dumps(manifest["summary"], ensure_ascii=True))


def verify(compare_source: bool = False):
    manifest = json.loads(MANIFEST.read_text("utf-8"))
    errors = []
    for row in manifest["files"]:
        target = WORKSPACE / row["target"]
        if not target.is_file() or digest(target.read_bytes()) != row["targetSha256"]:
            errors.append({"path": row["target"], "error": "目标缺失或哈希变化"})
        if compare_source:
            origin = Path(manifest["sourceRoot"]) / row["source"]
            if not origin.is_file() or digest(origin.read_bytes()) != row["sourceSha256"]:
                errors.append({"path": row["source"], "error": "原文件缺失或哈希变化"})
    if compare_source:
        live, _ = inventory(Path(manifest["sourceRoot"]))
        if {x.relative_to(Path(manifest["sourceRoot"])).as_posix() for x in live} != {x["source"] for x in manifest["files"]}:
            errors.append({"error": "原树文件集合发生变化"})
    result = {"date": "2026-12-06", "checked": len(manifest["files"]), "sourceCompared": compare_source, "errors": errors}
    (MANIFEST.parent / "源码保全核对.json").write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", "utf-8")
    print(json.dumps({"checked": result["checked"], "errors": len(errors), "sourceCompared": compare_source}))
    if errors:
        raise SystemExit(1)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path)
    parser.add_argument("--verify", action="store_true")
    parser.add_argument("--compare-source", action="store_true")
    parser.add_argument("--refresh", action="store_true")
    options = parser.parse_args()
    if options.verify:
        verify(options.compare_source)
    elif options.source:
        copy(options.source.resolve(strict=True), options.refresh)
    else:
        parser.error("指定 --source 或 --verify")
