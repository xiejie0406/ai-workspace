"""只读复核最终admin聚合日志、离线测试及可执行包，不启动服务。"""
import hashlib
import argparse
import json
from pathlib import Path
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[2]
E = ROOT / '文档/项目/KnowFlow企业智能体项目/证据'
LOG = E / 'admin-final-compatible-package.log'
EXPECTED = {
    'ruoyi-knowflow': {
        'com.ruoyi.knowflow.KnowFlowBoundaryMigrationTest': 7,
        'com.ruoyi.knowflow.KnowFlowHttpCompatibilityMigrationTest': 3,
        'com.ruoyi.knowflow.KnowFlowRouteNamespaceMigrationTest': 3,
        'com.ruoyi.knowflow.mcp.KnowFlowMcpMigrationTest': 4,
        'com.yupi.yuaiagent.medical.controller.KnowFlowMedicalUploadMigrationTest': 2,
    },
    'ruoyi-admin': {
        'com.ruoyi.knowflow.KnowFlowClasspathCompatibilityTest': 3,
        'com.qcloud.cos.internal.crypto.CosRuntimeCompatibilityTest': 1,
    },
}


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--build-root', default=str(ROOT))
    args = parser.parse_args()
    build_root = Path(args.build_root).resolve()
    jar = build_root / 'ruoyi-backend/ruoyi-admin/target/ruoyi-admin.jar'
    errors = []
    suites = []
    log = LOG.read_text('utf8', errors='replace')
    if '[INFO] BUILD SUCCESS' not in log or '[INFO] BUILD FAILURE' in log:
        errors.append('最终聚合日志未证明成功')
    for module, classes in EXPECTED.items():
        for name, count in classes.items():
            report = build_root / f'ruoyi-backend/{module}/target/surefire-reports/TEST-{name}.xml'
            xml = ET.parse(report).getroot()
            result = {k: int(xml.attrib[k]) for k in ['tests', 'failures', 'errors', 'skipped']}
            if result != dict(tests=count, failures=0, errors=0, skipped=0):
                errors.append(name + ': ' + str(result))
            if f'Tests run: {count}, Failures: 0, Errors: 0, Skipped: 0' not in log or f' in {name}' not in log:
                errors.append('最终日志未包含测试: ' + name)
            suites.append(dict(module=module, classname=name, **result,
                               report=report.relative_to(ROOT).as_posix(), report_sha256=digest(report)))
    with zipfile.ZipFile(jar) as archive:
        libs = sorted(n.removeprefix('BOOT-INF/lib/') for n in archive.namelist() if n.startswith('BOOT-INF/lib/'))
    relevant = [n for n in libs if any(s in n for s in ['knowflow', 'bcp', 'bcutil', 'bcjmail'])]
    for expected in ['ruoyi-knowflow-3.9.2.jar', 'knowflow-ai-compat-3.9.2.jar',
                     'bcprov-jdk18on-1.85.jar', 'bcpkix-jdk18on-1.85.jar', 'bcutil-jdk18on-1.85.jar']:
        if expected not in libs:
            errors.append('打包依赖缺失: ' + expected)
    if any('bcprov-jdk15on' in n or 'bcpkix-jdk15on' in n for n in libs):
        errors.append('打包仍存在旧BC artifact')
    result = dict(date='2026-12-06', scope='admin及其依赖的28模块聚合package、19项KnowFlow与4项admin离线检查；非全量业务/集成测试',
                  log=LOG.relative_to(ROOT).as_posix(), log_sha256=digest(LOG), suites=suites,
                  build_root=str(build_root), artifact=jar.relative_to(ROOT).as_posix(), artifact_sha256=digest(jar),
                  artifact_size=jar.stat().st_size, relevant_packaged_dependencies=relevant,
                  errors=errors, passed=not errors)
    (E / 'admin-final-compatibility-review.json').write_text(json.dumps(result, ensure_ascii=False, indent=2), 'utf8')
    print(json.dumps(dict(passed=not errors, tests=sum(s['tests'] for s in suites), dependencies=relevant, errors=errors), ensure_ascii=False))
    raise SystemExit(bool(errors))


if __name__ == '__main__':
    main()
