const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

// 仅核对源码覆盖；不读取原环境文件，也不以哈希相同代表业务接通。
const target = path.resolve(__dirname, '..');
const source = path.resolve(target, '../../参考项目/PaiFlow-main/console/frontend');
const excludedDirectories = new Set(['node_modules', '.git', 'dist', 'build', 'coverage']);
const deliberatelyExcluded = new Map([
  ['.env.development', '原环境配置不得带入若依环境'],
  ['.env.production', '原环境配置不得带入若依环境'],
  ['.env.test', '原环境配置不得带入若依环境'],
  ['CLAUDE.md', '参考工程指令不是目标项目协作规则'],
  ['deployment.yml', '原集群部署配置不适用于当前若依环境'],
  ['docker-entrypoint.sh', '旧身份与旧服务运行配置不直接复制'],
  ['Dockerfile', '原构建上下文与部署拓扑需按目标环境配置'],
  ['Dockerfile.dev', '原开发容器不作为本项目启动入口'],
  ['nginx.conf', '目标反向代理由若依部署环境提供'],
]);
const digest = file => crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex');
const result = { source: path.relative(target, source).replaceAll('\\', '/'), identical: [], adapted: [], missing: [], excluded: [] };

function walk(directory, relative = '') {
  for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
    const name = relative ? `${relative}/${entry.name}` : entry.name;
    if (entry.isDirectory()) {
      if (!excludedDirectories.has(entry.name)) walk(path.join(directory, entry.name), name);
      continue;
    }
    if (!entry.isFile()) throw new Error(`不支持的源码条目：${name}`);
    if (deliberatelyExcluded.has(name)) {
      result.excluded.push({ path: name, reason: deliberatelyExcluded.get(name) });
      continue;
    }
    const destination = path.join(target, name);
    if (!fs.existsSync(destination)) {
      result.missing.push(name);
      continue;
    }
    const originalHash = digest(path.join(source, name));
    const targetHash = digest(destination);
    if (originalHash === targetHash) result.identical.push(name);
    else result.adapted.push({ path: name, sourceSha256: originalHash, targetSha256: targetHash });
  }
}

walk(source);
const report = process.argv[2];
if (report) fs.writeFileSync(path.resolve(report), `${JSON.stringify(result, null, 2)}\n`, 'utf8');
console.log(JSON.stringify({ identical: result.identical.length, adapted: result.adapted.length, missing: result.missing, excluded: result.excluded.length, scope: '源码覆盖，不代表接口或业务验收通过' }, null, 2));
if (result.missing.length) process.exitCode = 1;
