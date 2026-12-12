import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),{parse}=require('@vue/compiler-sfc'),babel=require('@babel/parser')
const source=parse(fs.readFileSync(new URL('../components/nearby/list.vue',import.meta.url),'utf8')).descriptor.script.content
let clean=source;for(const n of babel.parse(source,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())clean=clean.slice(0,n.start)+clean.slice(n.end)
const options=(await import('data:text/javascript;base64,'+Buffer.from('const replyItem={}; const mapGetters=()=>({});'+clean).toString('base64'))).default
const requests=[];globalThis.uni={getStorageSync:()=>0}
for(const type of [0,1,2]){
 const vm={...options.data(),type,searchContent:'Bmarker MXUAT-SOCIAL-LOCAL-01',getList(t){requests.push({type:t,...this.queryParams})}}
 options.methods.init.call(vm);assert.equal(requests.at(-1).content,vm.searchContent);assert.equal(requests.at(-1).page,1)
 vm.searchContent='Amarker';options.watch.searchContent.call(vm,vm.searchContent);assert.equal(requests.at(-1).content,'Amarker')
 vm.type=2;options.methods.init.call(vm);assert.equal(requests.at(-1).content,'Amarker','重挂载/切换不丢既有条件')
 vm.searchContent='';options.methods.init.call(vm);assert.equal('content'in requests.at(-1),false)
}
console.log('PASS: existing search prop initializes all three list modes, survives tab/reload with pagination reset, later edits still query through original watcher, clearing text removes stale condition')
