import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),{parse}=require('@vue/compiler-sfc'),babel=require('@babel/parser')
let source=parse(fs.readFileSync(new URL('../components/nearby/list.vue',import.meta.url),'utf8')).descriptor.script.content
for(const n of babel.parse(source,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())source=source.slice(0,n.start)+source.slice(n.end)
const requests=[];globalThis.__load=(api,args)=>{let yes,no;const promise=new Promise((a,b)=>{yes=a;no=b});requests.push({api,args,resolve:yes,reject:no});return promise}
const o=(await import('data:text/javascript;base64,'+Buffer.from('const replyItem={};const mapGetters=()=>({});const getNearbyList=q=>globalThis.__load("all",q);const getMyTalkList=q=>globalThis.__load("my",q);'+source).toString('base64'))).default
let timers=[];const oldTimer=globalThis.setTimeout;globalThis.setTimeout=fn=>timers.push(fn);globalThis.uni={getStorageSync:()=>0,$off(){}}
const vm={...o.data(),type:0,searchContent:''},promises=[];for(const[k,f]of Object.entries(o.methods))vm[k]=f.bind(vm);const load=vm.getList;vm.getList=t=>{const p=load(t);promises.push(p);return p}
const response=(id,count=1)=>({data:Array.from({length:count},(_,i)=>({id:id+i,content:'单元样本'})),total:count})
const search=text=>{vm.searchContent=text;o.watch.searchContent.call(vm,text)}
vm.init();const initial=requests[0];search('B-public');assert.equal(initial.args.content,undefined);assert.equal(requests[1].args.content,'B-public');requests[1].resolve(response(20));await promises[1];assert.deepEqual(vm.list.map(x=>x.id),[20]);initial.resolve(response(1,10));await promises[0];assert.deepEqual(vm.list.map(x=>x.id),[20]);assert.equal(vm.searchContent,'B-public');assert.equal(vm.total,1)
search('old');const failure=requests.at(-1),failureP=promises.at(-1);search('new');requests.at(-1).resolve(response(30,2));await promises.at(-1);failure.reject(Error('old failed'));await failureP;assert.equal(vm.status,'loadmore');assert.deepEqual(vm.list.map(x=>x.id),[30,31])
const staleMask=timers.at(-1);search('pending');assert.equal(vm.showLoading,true);staleMask();assert.equal(vm.showLoading,true,'旧mask定时器不得隐藏新加载');const stale=requests.at(-1),staleP=promises.at(-1);vm.type=2;o.watch.type.call(vm,2);assert.equal(requests.at(-1).api,'my');requests.at(-1).resolve(response(40));await promises.at(-1);stale.resolve(response(99));await staleP;assert.deepEqual(vm.list.map(x=>x.id),[40]);assert.equal(vm.searchContent,'pending')
const before=requests.length;vm.getMore();assert.equal(vm.queryParams.page,2);vm.getMore();assert.equal(vm.queryParams.page,2);assert.equal(requests.length,before+1);requests.at(-1).resolve(response(41));await promises.at(-1);assert.deepEqual(vm.list.map(x=>x.id),[40,41])
vm.getMore();const page=requests.at(-1),pageP=promises.at(-1);search('reset');requests.at(-1).resolve(response(50));await promises.at(-1);page.resolve(response(42));await pageP;assert.deepEqual(vm.list.map(x=>x.id),[50]);assert.equal(vm.queryParams.page,1)
search('empty');requests.at(-1).resolve({data:[],total:0});await promises.at(-1);assert.equal(vm.status,'nomore');assert.equal(vm.loading,false);timers.at(-1)();assert.equal(vm.showLoading,false)
search('unmounted');const late=requests.at(-1),lateP=promises.at(-1);o.beforeUnmount.call(vm);late.resolve(response(77));await lateP;assert.deepEqual(vm.list,[])
globalThis.setTimeout=oldTimer
console.log('PASS: deferred initial unfiltered response cannot overwrite newer search; stale failure/mask/type/page/unmount cannot replace current results or state; paging does not advance twice while loading; committed search text remains')
