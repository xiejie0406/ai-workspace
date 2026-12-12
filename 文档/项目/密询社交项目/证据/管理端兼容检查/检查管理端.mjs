import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
const evidence = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(evidence, '../../../../../');
const frontend = path.join(root, 'frontend/admin-web');
const require = createRequire(path.join(frontend, 'package.json'));
const { parse, compileScript, compileTemplate } = require('@vue/compiler-sfc');
const { JSDOM } = require('jsdom');
const dom = new JSDOM('<!doctype html><html><body></body></html>', { url: 'http://localhost' });
for (const key of Object.getOwnPropertyNames(dom.window)) {
  if (!(key in globalThis)) Object.defineProperty(globalThis, key, { value: dom.window[key], configurable: true });
}
Object.defineProperty(globalThis, 'navigator', { value: dom.window.navigator, configurable: true });
globalThis.ResizeObserver = class { observe() {} unobserve() {} disconnect() {} };
globalThis.requestAnimationFrame = fn => setTimeout(fn, 0);
globalThis.cancelAnimationFrame = clearTimeout;
const Vue = require('vue');
const ElementPlus = require('element-plus').default;
const errors = [], warnings = [], compiled = [];
const fake = () => Promise.resolve({ rows: [{ id: 1, uid: 1, status: 0, crystalAmount: 0, rmbAmount: 0 }], total: 1, data: [] });
let mounted = 0;
const views = path.join(frontend, 'src/views/mixun');
for (const dir of fs.readdirSync(views, { withFileTypes: true }).filter(entry => entry.isDirectory())) {
  const file = path.join(views, dir.name, 'index.vue');
  const source = fs.readFileSync(file, 'utf8');
  const parsed = parse(source, { filename: file });
  const descriptor = parsed.descriptor;
  errors.push(...parsed.errors.map(error => [dir.name, String(error)]));
  try {
    compileScript(descriptor, { id: dir.name });
    errors.push(...compileTemplate({ source: descriptor.template.content, filename: file, id: dir.name }).errors.map(error => [dir.name, String(error)]));
    compiled.push(dir.name);
    if (/slot-scope|\.sync=|\.native=|dicts:/.test(source)) errors.push([dir.name, '发现Vue2旧语法']);
    for (const match of source.matchAll(/import\s*\{([^}]+)\}\s*from\s*["'](@\/[^"']+)["']/g)) {
      const apiFile = path.join(frontend, 'src', match[2].slice(2) + '.js');
      if (!fs.existsSync(apiFile)) continue;
      const api = fs.readFileSync(apiFile, 'utf8');
      for (const symbol of match[1].split(',').map(value => value.trim().split(/\s+as\s+/)[0]).filter(Boolean)) {
        if (!new RegExp('export (?:async )?(?:function|const|class) ' + symbol + '\\b').test(api)) errors.push([dir.name, 'API不存在导出: ' + symbol]);
      }
    }
    const symbols = {};
    const script = descriptor.script.content.replace(/import\s*\{([^}]+)\}\s*from\s*["']([^"']+)["'];?/g, (_, names, from) => {
      for (const name of names.split(',').map(value => value.trim()).filter(Boolean)) {
        symbols[name] = from === 'vue' ? Vue[name] : name === 'useDict' ? ((...keys) => Object.fromEntries(keys.map(key => [key, Vue.ref([])]))) : fake;
      }
      return '';
    });
    const component = new Function(...Object.keys(symbols), script.replace('export default', 'return'))(...Object.values(symbols));
    component.render = Vue.compile(descriptor.template.content);
    const app = Vue.createApp(component);
    app.use(ElementPlus);
    app.directive('hasPermi', {});
    for (const name of ['DictTag', 'RightToolbar', 'Pagination', 'ImagePreview', 'ImageUpload', 'Editor', 'FileUpload']) app.component(name, { render() { return Vue.h('span'); } });
    app.config.globalProperties.$modal = { msgSuccess() {}, msgWarning() {}, msgError() {}, confirm: () => Promise.resolve() };
    Object.assign(app.config.globalProperties, { parseTime: () => '', resetForm() {}, selectDictLabel: () => '', download() {} });
    app.config.errorHandler = error => errors.push([dir.name, error.message]);
    app.config.warnHandler = message => { if (/not defined on instance|Failed to resolve/.test(message)) warnings.push([dir.name, message]); };
    const container = document.createElement('div');
    document.body.append(container);
    app.mount(container);
    await Promise.resolve(); await Vue.nextTick(); await Vue.nextTick();
    app.unmount(); container.remove(); mounted++;
  } catch (error) { errors.push([dir.name, error.message]); }
}
const result = { checkedAt: new Date().toISOString(), scope: '32页SFC编译、API导出引用校验、真实Vue3+ElementPlus在JSDOM挂载；网络API、字典及共享业务组件隔离；不代表真实接口/权限/数据/业务验收通过', compiledPages: compiled.length, mountedPages: mounted, errors, warnings };
fs.writeFileSync(path.join(evidence, '检查结果.json'), JSON.stringify(result, null, 2));
console.log(JSON.stringify(result, null, 2));
process.exitCode = errors.length ? 1 : 0;
