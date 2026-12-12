"""将已验证密询编译目录装入不可变本地启动包；不覆盖共享target或正在运行的JAR。"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
from pathlib import Path
import uuid
import zipfile
import re
from analyze_schema import strip_java_comments

ROOT = Path(__file__).resolve().parents[2]
MODULE = ROOT / 'ruoyi-backend/ruoyi-mixun'


def sha(path):
    digest = hashlib.sha256()
    with path.open('rb') as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b''):
            digest.update(chunk)
    return digest.hexdigest()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--classes', required=True)
    args = parser.parse_args()
    classes = Path(args.classes).resolve()
    if not classes.is_relative_to(ROOT / '.runtime'):
        raise RuntimeError('只接受本工作区独立验证输出')
    # 每个活跃Java源必须有不早于源码的编译结果，避免拿旧target当最新实现。
    compiled, declaration_only = [], []
    for source in (MODULE / 'src/main/java').rglob('*.java'):
        code = strip_java_comments(source.read_text(encoding='utf-8-sig'))
        if source.name != 'package-info.java' and not re.search(r'\b(?:class|interface|enum|record)\s+\w+', code):
            declaration_only.append(source.relative_to(MODULE).as_posix())
            continue
        target = classes / source.relative_to(MODULE / 'src/main/java').with_suffix('.class')
        if not target.is_file() or target.stat().st_mtime_ns < source.stat().st_mtime_ns:
            raise RuntimeError('存在未编译或过期类：' + source.name)
        compiled.append(target)
    nested_bytes = io.BytesIO()
    with zipfile.ZipFile(nested_bytes, 'w', zipfile.ZIP_DEFLATED) as output:
        entries = {target.relative_to(classes).as_posix(): target for target in classes.rglob('*.class')}
        entries.update({resource.relative_to(MODULE / 'src/main/resources').as_posix(): resource
                        for resource in (MODULE / 'src/main/resources').rglob('*') if resource.is_file()})
        # Spring的classpath包扫描需要目录资源；仅含.class字节的ZIP能加载类但无法发现组件。
        directories = {'META-INF/'}
        for name in entries:
            parts = name.split('/')
            directories.update('/'.join(parts[:index]) + '/' for index in range(1, len(parts)))
        for directory in sorted(directories):
            output.writestr(directory, b'')
        output.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\n\r\n')
        for name, target in sorted(entries.items()):
            output.write(target, name)
        if 'com/ruoyi/mixun/' not in directories:
            raise RuntimeError('缺少Spring业务包目录资源')
    nested = nested_bytes.getvalue()
    baseline = ROOT / 'ruoyi-backend/ruoyi-admin/target/ruoyi-admin.jar'
    before = sha(baseline)
    destination = ROOT / '.runtime/mixun-verification'
    destination.mkdir(exist_ok=True, parents=True)
    temporary = destination / ('mixun-runtime-' + uuid.uuid4().hex + '.jar')
    with zipfile.ZipFile(baseline) as original, zipfile.ZipFile(temporary, 'w') as output:
        names = original.namelist()
        candidates = [name for name in names if name.startswith('BOOT-INF/lib/ruoyi-mixun-') and name.endswith('.jar')]
        if len(candidates) != 1 or 'BOOT-INF/classes/com/ruoyi/RuoYiApplication.class' not in names:
            raise RuntimeError('原若依启动包结构不符合已核对入口')
        entry = candidates[0]
        for info in original.infolist():
            if info.filename == entry:
                info.compress_type = zipfile.ZIP_STORED
                output.writestr(info, nested)
            else:
                output.writestr(info, original.read(info))
    if sha(baseline) != before:
        raise RuntimeError('共享启动包在复制期间变化，当前产物不启用')
    digest = sha(temporary)
    final = destination / f'ruoyi-mixun-local-{digest}.jar'
    temporary.rename(final)
    with zipfile.ZipFile(final) as check:
        if check.testzip() is not None or hashlib.sha256(check.read(entry)).hexdigest() != hashlib.sha256(nested).hexdigest():
            raise RuntimeError('本地启动包独立回读不一致')
    evidence = {'baselineJarSha256': before, 'runtimeJar': str(final.relative_to(ROOT)), 'runtimeJarSha256': digest,
                'compiledClassesDirectory': str(classes.relative_to(ROOT)), 'sourceFileCount': len(compiled),
                'noActiveTypeDeclarationSources': declaration_only,
                'explicitPackageDirectoryEntryCount': len(directories),
                'mixunNestedJarSha256': hashlib.sha256(nested).hexdigest(),
                'scope': '保留已构建若依唯一启动入口和依赖，替换本次验证的密询模块；尚未启动/业务验收'}
    report = ROOT / '文档/项目/密询社交项目/证据/后端兼容检查/本地启动包.json'
    report.parent.mkdir(exist_ok=True, parents=True)
    report.write_text(json.dumps(evidence, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(evidence, ensure_ascii=False))


if __name__ == '__main__':
    main()
