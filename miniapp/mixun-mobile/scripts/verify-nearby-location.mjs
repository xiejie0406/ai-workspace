import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire} from 'node:module'
const require=createRequire(import.meta.url)
const {parse}=require('@vue/compiler-sfc'), babel=require('@babel/parser')
const read=p=>fs.readFileSync(new URL('../'+p,import.meta.url),'utf8')
async function options(path,prelude=''){
 const source=parse(read(path)).descriptor.script.content
 let clean=source
 for(const n of babel.parse(source,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())clean=clean.slice(0,n.start)+clean.slice(n.end)
 return(await import('data:text/javascript;base64,'+Buffer.from(prelude+clean).toString('base64'))).default
}
const parent=await options('pages/tabber/nearby/nearby.vue','const List={}; const mapGetters=()=>({});')
let gps=0, pending, calls=[],listeners=new Map()
const storage=new Map()
globalThis.uni={getStorageSync:k=>storage.get(k),$emit(){},$on:(n,f)=>listeners.set(n,f),$off:(n,f)=>{assert.equal(listeners.get(n),f);listeners.delete(n)},showToast(){},getLocation(o){gps++;pending=o}}
const vm={...parent.data(),isAgreeAddr:0,addrLoading:0}
for(const [k,f]of Object.entries(parent.methods))vm[k]=f.bind(vm)
vm.$store={dispatch:(name,value)=>{if(name.endsWith('updateAddrLoading'))vm.addrLoading=value;else if(name.endsWith('updateLatAndLog')){vm.isAgreeAddr=value.isagree;for(const k of ['isAgreeAddr','latitude','longitude'])storage.set(k,k==='isAgreeAddr'?value.isagree:value[k])}}}
for(const type of [0,2]){vm.type=type;vm.syncListAccess();assert.equal(parent.computed.showList.call(vm),true);assert.equal(vm.showTips,false);vm.getLocal();assert.equal(gps,0)}
vm.type=1;vm.syncListAccess();assert.equal(vm.showTips,true);assert.equal(parent.computed.showList.call(vm),false)
vm.getLocal();assert.equal(gps,1);pending.fail();assert.equal(vm.addrLoading,0);assert.equal(parent.computed.showList.call(vm),false)
vm.type=2;vm.syncListAccess();assert.equal(parent.computed.showList.call(vm),true);assert.equal(gps,1)
vm.type=1;vm.getLocal();pending.success({latitude:31.2,longitude:121.4});assert.equal(parent.computed.showList.call(vm),true);assert.equal(storage.get('latitude'),31.2)
const list=await options('components/nearby/list.vue',`const replyItem={}; const mapGetters=()=>({}); const getNearbyList=async q=>{globalThis.__calls.push({api:'all-nearby',...q});return {data:[],total:0}};const getMyTalkList=async q=>{globalThis.__calls.push({api:'my',...q});return {data:[],total:0}};`)
globalThis.__calls=[]
const child={...list.data(),showFlag:true,isAgreeAddr:0,latitude:null,longitude:null,formatIsMore:()=>false}
for(const [k,f]of Object.entries(list.methods))child[k]=f.bind(child)
for(const type of [0,2]){child.queryParams={page:1,size:10,latitude:88,longitude:99};child.getList(type);await Promise.resolve();const q=globalThis.__calls.at(-1);assert.equal('latitude'in q,false);assert.equal('longitude'in q,false)}
assert.equal(globalThis.__calls[0].api,'all-nearby');assert.equal(globalThis.__calls[1].api,'my')
child.getList(1);assert.equal(globalThis.__calls.length,2)
child.isAgreeAddr=1;child.latitude=31.2;child.longitude=121.4;child.getList(1);assert.equal(globalThis.__calls.at(-1).latitude,31.2)
child.isAgreeAddr=0;child.handleDelete({id:1});assert.equal(child.showTips,false);assert.equal(child.deleteId,null)
list.mounted.call(child);assert.equal(listeners.size,2);list.beforeUnmount.call(child);assert.equal(listeners.size,0)
assert.match(read('components/nearby/list.vue'),/v-if="hasDistance\(item\)">在/)
console.log('PASS: all/my load without GPS or coordinate parameters; nearby asks and requires actual location; denial returns to ordinary lists; deletion guard and listener cleanup preserved')
