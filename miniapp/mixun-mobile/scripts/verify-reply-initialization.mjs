import assert from 'node:assert/strict'
import fs from 'node:fs'
import vm from 'node:vm'
import { createRequire } from 'node:module'
const require=createRequire(import.meta.url)
const Vue=require('vue')
const {renderToString}=require('@vue/server-renderer')
const {parse}=require('@vue/compiler-sfc')
const {compile}=require('@vue/compiler-dom')
const babel=require('@babel/parser')
const root=new URL('../',import.meta.url)
const old=fs.readFileSync(new URL('../../../.runtime/mixun-verification/h5-ready-1d6197905cc2/assets/icon_collapse.yDyj_2V9.js',import.meta.url),'utf8')
// 取真实生产故障组件声明，按原导入名填轻量依赖，保留原const初始化语义。
const ast=babel.parse(old,{sourceType:'module'})
const faulty=ast.program.body.find(n=>n.type==='VariableDeclaration' && n.declarations.some(d=>d.id.name==='L'))
assert.ok(faulty)
assert.throws(()=>new Function('k','A',old.slice(faulty.start,faulty.end))((v)=>v,()=>({})),/before initialization/)
const source=fs.readFileSync(new URL('components/nearby/replyitem.vue',root),'utf8')
const {descriptor}=parse(source)
assert.doesNotMatch(descriptor.script.content,/import replyitem|components:\s*\{\s*replyitem/)
const options=(await import('data:text/javascript;base64,'+Buffer.from('const mapGetters=()=>({isDark(){return 0}});'+descriptor.script.content.replace(/^\s*import .*$/gm,'')).toString('base64'))).default
options.render=new Function('Vue',compile(descriptor.template.content,{mode:'function'}).code)(Vue)
const replies=[{id:1,userinfo:{nickname:'一级验收'},replyName:'父评论',commentContent:'一级内容',replyList:[{id:2,userinfo:{nickname:'二级验收'},replyName:'一级验收',commentContent:'二级内容',replyList:[]}]}]
const app=Vue.createSSRApp(options,{replyList:replies,uid:99,talkid:7})
app.component('u-icon',{render:()=>Vue.h('span')})
const html=await renderToString(app)
for(const text of ['一级验收','一级内容','二级验收','二级内容'])assert.ok(html.includes(text),text)
console.log('PASS: original production const self-reference reproduces TDZ; fixed real Vue component initializes and recursively renders two reply levels without self-import')

// 隔离浏览器依赖，按真实 ESM 导入/导出初始化故障与修复后的整个生产chunk。
if (typeof vm.SourceTextModule !== 'function') throw new Error('请使用 node --experimental-vm-modules scripts/verify-reply-initialization.mjs')
async function initializeChunk(code) {
  const context=vm.createContext({console})
  const module=new vm.SourceTextModule(code,{context})
  await module.link(async specifier=>{
    const imports=babel.parse(code,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration'&&n.source.value===specifier)
    const names=[...new Set(imports.flatMap(n=>n.specifiers.map(s=>s.type==='ImportDefaultSpecifier'?'default':s.imported.name)))]
    return new vm.SyntheticModule(names,function(){for(const n of names)this.setExport(n,(value)=>value||{})},{context})
  })
  await module.evaluate()
}
await assert.rejects(()=>initializeChunk(old),/before initialization/)
const assets=new URL('dist/build/h5/assets/',root)
const fixedName=fs.readdirSync(assets).find(n=>n.startsWith('icon_collapse.')&&n.endsWith('.js'))
assert.ok(fixedName,'修复后的生产chunk存在')
const fixed=fs.readFileSync(new URL(fixedName,assets),'utf8')
await initializeChunk(fixed)
console.log('PASS: whole original production ESM chunk throws TDZ; whole rebuilt production ESM chunk initializes with isolated browser dependencies')
