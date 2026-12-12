import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),{parse}=require('@vue/compiler-sfc'),babel=require('@babel/parser')
const source=parse(fs.readFileSync(new URL('../pages/tabber/nearby/edit.vue',import.meta.url),'utf8')).descriptor.script.content
let clean=source;for(const n of babel.parse(source,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())clean=clean.slice(0,n.start)+clean.slice(n.end)
const options=(await import('data:text/javascript;base64,'+Buffer.from('const mapGetters=()=>({});const upload={};const addNearbyTalk=args=>globalThis.__save(args);'+clean).toString('base64'))).default
let calls=[],resolve,reject,timers=[],navigation=0,gps=0
const originalTimer=globalThis.setTimeout;globalThis.setTimeout=f=>timers.push(f)
globalThis.uni={showToast(){},switchTab(){navigation++},getLocation(){gps++}}
globalThis.__save=args=>{calls.push(args);return new Promise((yes,no)=>{resolve=yes;reject=no})}
const make=extra=>({...options.data(),content:'普通说说原文',isAgreeAddr:0,latitude:0,longitude:0,...extra})
let vm=make();const pending=options.methods.release.call(vm);assert.equal(calls.length,1);assert.deepEqual(calls[0],{content:'普通说说原文',img:''});assert.equal(await options.methods.release.call(vm),false);assert.equal(calls.length,1)
resolve({msg:'本地直接发布，未接入内容审核'});assert.equal(await pending,true);assert.equal(vm.clickFlag,false);assert.equal(vm.content,'普通说说原文');assert.equal(await options.methods.release.call(vm),false);timers.shift()();assert.equal(navigation,1)
vm=make({isAgreeAddr:1,latitude:31.2,longitude:121.4});let result=options.methods.release.call(vm);assert.equal(calls.at(-1).latitude,31.2);reject(Error('offline'));assert.equal(await result,false);assert.equal(vm.clickFlag,true);assert.equal(vm.content,'普通说说原文');result=options.methods.release.call(vm);assert.equal(calls.length,3);reject(Error('offline'));await result
for(const extra of [{isAgreeAddr:0,latitude:31.2,longitude:121.4},{isAgreeAddr:1,latitude:0,longitude:0},{isAgreeAddr:1,latitude:null,longitude:null},{isAgreeAddr:1,latitude:999,longitude:9}]){vm=make(extra);result=options.methods.release.call(vm);assert.equal('latitude'in calls.at(-1),false);assert.equal('longitude'in calls.at(-1),false);reject(Error('offline'));await result}
let count=calls.length;assert.equal(await options.methods.release.call(make({content:'   '})),false);assert.equal(calls.length,count);assert.equal(gps,0)
globalThis.setTimeout=originalTimer
console.log('PASS: no-GPS ordinary publish omits unknown/default/unauthorized coordinates; valid authorized coordinates retained; pending/success cannot double-submit, failure unlocks with draft preserved; blank rejected; zero getLocation calls')
