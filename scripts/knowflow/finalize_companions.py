"""配套工程若依适配与导入清单复核；不启动任何服务。"""
from pathlib import Path
import hashlib
import json
import re

ROOT = Path(__file__).resolve().parents[2]
EVIDENCE = ROOT / '文档/项目/KnowFlow企业智能体项目/证据/companion-mapping.json'


def main():
    desktop = ROOT / 'frontend/desktop/knowflow-desktop'
    package_path = desktop / 'package.json'
    package = json.loads(package_path.read_text(encoding='utf-8'))
    package['scripts'].update({
        'build:frontend': 'npm --prefix ../../admin-web run build:prod',
        'build:backend': 'mvn -f ../../../ruoyi-backend/pom.xml -pl ruoyi-admin -am -DskipTests package',
        'prepare:dist': 'node -e "console.log(\'Desktop uses the configured RuoYi web deployment\')"',
        'build': 'electron-builder --dir',
        'dist': 'electron-builder --win portable',
        'test:integration': 'node --test tests/*.test.cjs'
    })
    package['build']['files'] = ['electron/**/*', 'package.json']
    package['build'].pop('extraResources', None)
    package_path.write_text(json.dumps(package, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

    agent = ROOT / 'frontend/desktop/knowflow-price-compare'
    path = agent / 'src/main.js'
    source = path.read_text(encoding='utf-8')
    if 'PRICE_AGENT_ENABLED' not in source:
        source = source.replace("  controlServer = createControlServer(service, {", "  if (process.env.PRICE_AGENT_ENABLED === 'true') controlServer = createControlServer(service, {")
    source = re.sub(r"token: process\.env\.PRICE_AGENT_TOKEN \|\| '[^']*'", 'token: process.env.PRICE_AGENT_TOKEN', source)
    path.write_text(source, encoding='utf-8')
    path = agent / 'src/localServer.js'
    source = path.read_text(encoding='utf-8')
    source = source.replace('function sendJson(res, statusCode, body)', 'function sendJson(res, statusCode, body)')
    source = source.replace("'access-control-allow-origin': 'http://localhost:3000'", "'access-control-allow-origin': process.env.KNOWFLOW_WEB_ORIGIN || 'http://127.0.0.1:5173'")
    if 'PRICE_AGENT_TOKEN must be explicitly configured' not in source:
        source = source.replace('function createControlServer(service, options) {', "function createControlServer(service, options) {\n  if (!options.token || options.token.length < 16) throw new Error('PRICE_AGENT_TOKEN must be explicitly configured with at least 16 characters');\n  if (!['127.0.0.1', 'localhost', '::1'].includes(options.host)) throw new Error('Local agent must bind to loopback');")
    if "if (req.headers['x-agent-token'] !== options.token)" not in source:
        source = source.replace('      if (req.url === \'/api/health\'', "      if (req.headers['x-agent-token'] !== options.token) {\n        sendJson(res, 401, { ok: false, message: 'Unauthorized local agent request' });\n        return;\n      }\n\n      if (req.url === '/api/health'")
    path.write_text(source, encoding='utf-8')

    mcp = ROOT / 'ruoyi-backend/knowflow-image-search-mcp'
    path = mcp / 'src/main/java/com/yupi/yuimagesearchmcpserver/tools/ImageSearchTool.java'
    source = path.read_text(encoding='utf-8')
    source = re.sub(r'private static final String API_KEY = "[^"]*";', 'private static final String API_KEY = System.getenv("KNOWFLOW_PEXELS_API_KEY");', source)
    if 'KNOWFLOW_PEXELS_API_KEY is not configured' not in source:
        source = source.replace('// 设置请求头（包含API密钥）', 'if (StrUtil.isBlank(API_KEY)) throw new IllegalStateException("KNOWFLOW_PEXELS_API_KEY is not configured");\n        // 设置请求头（包含API密钥）')
    path.write_text(source, encoding='utf-8')
    path = mcp / 'src/main/resources/application.yml'
    source = path.read_text(encoding='utf-8').replace('  port: 8127', '  port: ${KNOWFLOW_MCP_PORT:8127}\n  address: 127.0.0.1')
    path.write_text(source, encoding='utf-8')

    manifest = json.loads(EVIDENCE.read_text(encoding='utf-8'))
    remaining, removed = [], list(manifest.get('excludedRuntimeData', []))
    allowed = ROOT / 'scripts/knowflow/legacy'
    for entry in manifest['entries']:
        target = ROOT / entry['target']
        parts = Path(entry['source']).parts
        if parts[0] == 'scripts' and any(x in {'input', 'output'} for x in parts):
            # 只逐文件清理由本工具刚导入且内容未变化的运行数据，绝不递归删除目录。
            target.resolve().relative_to(allowed.resolve())
            if target.exists():
                if hashlib.sha256(target.read_bytes()).hexdigest() != entry['importSha256']:
                    raise RuntimeError(f'运行数据已被修改，停止清理: {entry["target"]}')
                target.unlink()
            removed.append({'source': entry['source'], 'reason': '实际脚本输入输出数据不属于迁移源码；来源清单另列排除'})
            continue
        if not target.exists():
            raise RuntimeError(f'配套源码缺失: {entry["target"]}')
        entry['targetSha256'] = hashlib.sha256(target.read_bytes()).hexdigest()
        entry['adapted'] = entry['targetSha256'] != entry['importSha256']
        remaining.append(entry)
    manifest['entries'] = remaining
    manifest['excludedRuntimeData'] = removed
    EVIDENCE.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({'activeFiles': len(remaining), 'excludedRuntimeData': len(removed)}, ensure_ascii=False))


if __name__ == '__main__':
    main()
