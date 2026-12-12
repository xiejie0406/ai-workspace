import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),Vue=require('vue'),{parse}=require('@vue/compiler-sfc'),{compile}=require('@vue/compiler-dom'),babel=require('@babel/parser')
const read=p=>fs.readFileSync(new URL('../'+p,import.meta.url),'utf8')
let slotRow={uid:99,status:0,icon:''};
const utility=read('src/utils/ruoyi.js');const timeNode=babel.parse(utility,{sourceType:'module'}).program.body.find(n=>n.type==='ExportNamedDeclaration'&&n.declaration?.id?.name==='parseTime').declaration;const actualParseTime=new Function(utility.slice(timeNode.start,timeNode.end)+';return parseTime')();
const queue=[];let saves=[],unbans=[],lists=0,confirmed=true,resolveSave,rejectSave
const paper={id:71,status:0,remark:'原审核备注',qaPaperListReply:{passRate:80,qaQuestionListReplies:[{id:1,title:'预览题一',questionType:1,qaAnswers:[{id:10,isAnswer:1,optionContent:'原正确答案'},{id:11,isAnswer:0,optionContent:'原其他答案'}]},{id:2,title:'预览题二',qaAnswers:[]}]}}
globalThis.__api={listUserWalletBalance:async()=>({rows:[],total:0}),getQaPaper:async()=>({data:structuredClone(paper)}),listQaPaper:async()=>({rows:[],total:0}),listUserIntercept:async()=>{lists++;return {rows:[],total:0}},delUserIntercept:(uid,radio)=>{saves.push({uid,radio});return new Promise((yes,no)=>{resolveSave=yes;rejectSave=no})},delUserInterceptCancel:async uid=>{unbans.push(uid);return {}}}
async function options(file){const d=parse(read(file)).descriptor;let s=d.script.content;for(const n of babel.parse(s,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())s=s.slice(0,n.start)+s.slice(n.end);const o=(await import('data:text/javascript;base64,'+Buffer.from('const reactive=v=>v;const useDict=()=>({qa_paper_status:[],question_type:[]});const {getQaPaper,listQaPaper,listUserIntercept,delUserIntercept,delUserInterceptCancel,listUserWalletBalance}=globalThis.__api;'+s).toString('base64'))).default;o.render=new Function('Vue',compile(d.template.content,{mode:'function',prefixIdentifiers:true}).code)(Vue);return o}
const renderer=Vue.createRenderer({createElement:type=>({type,style:{},props:{},children:[]}),createText:text=>({text}),createComment:text=>({text}),setText:(n,t)=>n.text=t,setElementText:(n,t)=>n.text=t,insert(n,p){p.children.push(n);n.parent=p},remove(n){if(n.parent)n.parent.children=n.parent.children.filter(x=>x!==n)},parentNode:n=>n.parent,nextSibling:()=>null,patchProp(n,k,old,v){n.props[k]=v}})
const flatten=n=>[n,...(n.children||[]).flatMap(flatten)]
const text=n=>flatten(n).map(x=>x.text||'').join('')
function mount(o){const root={children:[]},app=renderer.createApp(o);for(const d of ['loading','hasPermi'])app.directive(d,{});for(const n of ['ElAlert','ElForm','ElFormItem','ElInput','ElSelect','ElOption','ElDatePicker','ElTable','ElTableColumn','ElButton','ElDialog','ElRow','ElCol','ElTag','ElRadioGroup','ElRadioButton','ElImage','ElTooltip','DictTag','Pagination','RightToolbar'])app.component(n,{name:n,inheritAttrs:false,props:['modelValue'],setup(p,{slots,attrs}){return()=>Vue.h(n==='ElButton'?'button':'stub',attrs,[slots.default?.({row:slotRow}),slots.footer?.()])}});app.config.globalProperties.$modal={msgSuccess(){queue.push('success')},confirm:()=>confirmed?Promise.resolve():Promise.reject(Error('cancel'))};app.config.globalProperties.resetForm=()=>{};app.config.globalProperties.selectDictLabel=()=>'';app.config.globalProperties.parseTime=actualParseTime;return{root,app,vm:app.mount(root)}}
const tick=async()=>{await Promise.resolve();await Vue.nextTick();await Promise.resolve();await Vue.nextTick()}
const qa=mount(await options('src/views/mixun/qaPaper/index.vue'));await tick();qa.vm.handleUpdate({id:71});await tick();let li=flatten(qa.root).find(n=>n.type==='li'&&text(n).includes('原正确答案'));assert.ok(li);assert.equal(li.props.onClick,undefined,'审核预览不能调用缺失handler或改答案');assert.equal(qa.vm.quesList[0].qaAnswers[0].isAnswer,1);qa.vm.nextQues();await tick();assert.equal(qa.vm.quesIndex,1);qa.vm.preQues();assert.equal(qa.vm.quesIndex,0);qa.app.unmount()
const user=mount(await options('src/views/mixun/userIntercept/index.vue'));await tick();user.vm.forbiddenLogin(99);user.vm.radio='7';await tick();const confirm=flatten(user.root).find(n=>n.type==='button'&&text(n)==='确 定');assert.ok(confirm);let before=lists;const save=confirm.props.onClick();assert.equal(user.vm.open,true);assert.equal(lists,before);assert.deepEqual(saves,[{uid:99,radio:'7'}]);resolveSave({});await save;await tick();assert.equal(user.vm.open,false);assert.equal(lists,before+1)
user.vm.forbiddenLogin(99);await tick();const failed=user.vm.submitForm();rejectSave(Error('rejected'));await assert.rejects(failed);assert.equal(user.vm.open,true);assert.equal(lists,before+1)
before=lists;confirmed=false;await user.vm.forbiddenLoginCancel(99);assert.equal(unbans.length,0);assert.equal(lists,before);confirmed=true;await user.vm.forbiddenLoginCancel(99);await tick();assert.deepEqual(unbans,[99]);assert.equal(lists,before+1);user.app.unmount()
console.log('PASS: mounted QA preview is read-only and pagination works; mounted ban confirm closes/refreshes only on save success; rejected save retains dialog; cancelled unban makes zero writes, successful unban refreshes same UID contract')

for(const sample of [
 {row:{uid:99,status:0,unlockTime:null},expected:'—'},
 {row:{uid:99,status:1,unlockTime:null},expected:'—'},
 {row:{uid:99,status:2,unlockTime:null},expected:'未设置到期时间'},
 {row:{uid:99,status:2,unlockTime:'2026-12-07 18:02:03'},expected:'2026-12-07 18:02:03'}
]){slotRow={...sample.row,icon:''};const page=mount(await options('src/views/mixun/userIntercept/index.vue'));await tick();const column=flatten(page.root).find(n=>n.props?.label==='禁登到期');assert.ok(column);assert.equal(column.props.prop,'unlockTime');assert.equal(text(column),sample.expected);page.app.unmount()}
const values=[...read('src/views/mixun/userIntercept/index.vue').matchAll(/<el-radio-button value="(\d+)"/g)].map(m=>m[1]);assert.deepEqual(values,['1','3','7','30','180','365','730','999'])
console.log('PASS: mounted expiry column uses unlockTime with real RuoYi parseTime including seconds; normal-null and banned-null differ; all eight duration values preserved')

for(const sample of [{level:null,expected:'—'},{level:0,expected:'0'},{level:1,expected:'1'}]){
 slotRow={uid:99,memberLevel:sample.level};const page=mount(await options('src/views/mixun/userWalletBalance/index.vue'));await tick();const column=flatten(page.root).find(n=>n.props?.label==='会员等级');assert.ok(column);assert.equal(text(column),sample.expected);page.app.unmount()
}
console.log('PASS: mounted wallet level keeps genuine zero, shows authoritative one and missing-profile dash; display does not change balances or trigger writes')
