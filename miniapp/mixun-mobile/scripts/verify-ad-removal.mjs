import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire} from 'node:module'
const require=createRequire(import.meta.url)
const {parse}=require('@vue/compiler-sfc')
const babel=require('@babel/parser')
const root=new URL('../',import.meta.url)
const read=p=>fs.readFileSync(new URL(p,root),'utf8')
const {isLegacyAdEntry}=await import('data:text/javascript;base64,'+Buffer.from(read('utils/advertisement.js')).toString('base64')); globalThis.isLegacyAdEntry=isLegacyAdEntry
async function options(path,prelude=''){
 const script=parse(read(path)).descriptor.script.content
 babel.parse(script,{sourceType:'module'})
 const imports=babel.parse(script,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration'); let clean=script; for(const n of imports.reverse())clean=clean.slice(0,n.start)+clean.slice(n.end); return (await import('data:text/javascript;base64,'+Buffer.from(prelude+clean).toString('base64'))).default
}
let feedCalls=0
const nearby=await options('components/nearby/list.vue','const replyItem={}; const mapGetters=()=>({}); const getNearbyList=async()=>{globalThis.__feedCalls++;return {data:[{id:1,userinfo:{uid:2},content:"普通动态",img:"/static/mixun-uat/post-cover.svg"}],total:1}};')
globalThis.__feedCalls=0
globalThis.uni={getStorageSync:()=>0}
// 真实init直接进入真实getList；广告入口完全不存在，旧广告服务即使故障也无依赖。
const vm={...nearby.data(),type:0,showFlag:true,formatIsMore:nearby.methods.formatIsMore}
vm.getList=t=>nearby.methods.getList.call(vm,t)
nearby.methods.init.call(vm)
await new Promise(resolve=>setTimeout(resolve,0))
assert.equal(globalThis.__feedCalls,1);assert.equal(vm.list[0].id,1);assert.equal(vm.loading,false)
assert.equal('latitude' in vm.queryParams,false);assert.equal('longitude' in vm.queryParams,false)
assert.equal(nearby.methods.initAdlist,undefined);assert.equal(nearby.watch.list,undefined)
const chat=await options('components/chats/chatmsg.vue','const emojifontPopup={}; const mapGetters=()=>({}); const mapState=()=>({});')
const normal=[{id:1,adId:11,msgType:1,quoteMsgId:2},{id:2,adId:10,msgType:2,msgContent:{pic:"/static/test.svg"}},{id:3,msgType:3},{id:4,adId:12,content:'真实动态',userinfo:{uid:2},msgType:4}]
const oldAd={adId:9,msgType:2}
assert.deepEqual(chat.computed.messageItems.call({msgList:[...normal,oldAd]}),normal)
assert.deepEqual(nearby.computed.visibleList.call({list:[...normal,oldAd]}),normal)
assert.equal(chat.methods.initAdlist,undefined)
for(const file of ['components/chats/chatmsg.vue','components/nearby/list.vue','App.vue']){
 const s=read(file);assert.doesNotMatch(s,/getAdList|updateAdClick|updateAdFeedback|plus\.device\.getInfo|getHardwareAddress|plus\.runtime\.install/)
}
for(const file of ['api/ad.js','pagesOnw/home/adweb.vue','utils/mac.js']) assert.equal(fs.existsSync(new URL(file,root)),false)
assert.doesNotMatch(read('pages.json'),/home\/adweb/)
const storage=new Map([['token','existing-session'],['uid',77],['imei','old'],['mac','old'],['getDevice',1],['comparams',JSON.stringify({os:1,ver:'1',imei:'old',oaid:'old',mac:'old',deviceId:'old'})]])
globalThis.uni={getStorageSync:k=>storage.get(k),setStorageSync:(k,v)=>storage.set(k,v),removeStorageSync:k=>storage.delete(k)}
let cfg=read('utils/config.js').replace(/^import .*$/m,"const runtime={apiBase:'http://127.0.0.1:8096/mixun/api/',miniAppId:''}")
const {getParams}=await import('data:text/javascript;base64,'+Buffer.from(cfg).toString('base64'))
const params=getParams();for(const k of ['imei','oaid','mac','deviceId']) assert.equal(params[k],undefined)
assert.equal(params.os,1);assert.equal(params.ver,'1');assert.equal(storage.get('token'),'existing-session');assert.equal(storage.get('uid'),77)
for(const p of ['pagesOnw/home/cashout.vue','pagesOnw/home/vipservice.vue','pagesOnw/home/realauth.vue'])assert.ok(fs.existsSync(new URL(p,root)))
console.log(JSON.stringify({result:'PASS',ordinaryFeedCalls:globalThis.__feedCalls,normalMediaAndQuoteRetained:normal.length,oldAdFiltered:1,sessionPreserved:true,scope:'offline actual methods, no HTTP/DB/browser'}))
