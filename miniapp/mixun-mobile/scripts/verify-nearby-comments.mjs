import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),Vue=require('vue')
const {parse}=require('@vue/compiler-sfc'),{compile}=require('@vue/compiler-dom'),babel=require('@babel/parser')
const read=p=>fs.readFileSync(new URL('../'+p,import.meta.url),'utf8')
globalThis.formatNearbyComments=(await import('data:text/javascript;base64,'+Buffer.from(read('utils/nearby-comments.js')).toString('base64'))).formatNearbyComments
globalThis.canShowDistance=(await import('data:text/javascript;base64,'+Buffer.from(read('utils/location-display.js')).toString('base64'))).canShowDistance
let policyCalls=0,policy={mode:'LOCAL_DIRECT',automaticAudit:false,notice:'本地直接发布，未接入内容审核'}
globalThis.__policy=()=>{policyCalls++;return Promise.resolve({data:policy})}
async function options(path,prelude=''){
 const {descriptor}=parse(read(path));let clean=descriptor.script.content
 for(const n of babel.parse(clean,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration').reverse())clean=clean.slice(0,n.start)+clean.slice(n.end)
 const o=(await import('data:text/javascript;base64,'+Buffer.from('const mapGetters=()=>({isDark(){return 0}});'+prelude+clean).toString('base64'))).default
 o.render=new Function('Vue',compile(descriptor.template.content,{mode:'function',prefixIdentifiers:true,isNativeTag:t=>['view','scroll-view','image','text','i'].includes(t)}).code)(Vue)
 return o
}
const reply=await options('components/nearby/replyitem.vue')
const component=await options('components/nearby/list.vue',"const replyItem={};const isLegacyAdEntry=()=>false;const getPublishingPolicy=()=>globalThis.__policy();")
const edit=await options('pages/tabber/nearby/edit.vue',"const upload={};const getPublishingPolicy=()=>globalThis.__policy();")
const renderer=Vue.createRenderer({createElement:type=>({type,props:{},children:[]}),createText:text=>({text}),createComment:text=>({text}),setText:(n,t)=>n.text=t,setElementText:(n,t)=>n.text=t,insert(n,p){p.children.push(n);n.parent=p},remove(){},parentNode:n=>n.parent,nextSibling:()=>null,patchProp(n,k,old,v){n.props[k]=v}})
const user={uid:1,nickname:'验收用户',sex:1,icon:'/static/a.svg'}
const deepest={id:13,uid:1,userinfo:user,replyName:'二级',commentContent:'三级回复内容',replyList:[]}
const second={id:12,uid:1,userinfo:user,replyName:'一级',commentContent:'二级回复内容',replyList:[deepest]}
const first={id:11,commentId:0,uid:1,userinfo:user,commentContent:'一级评论内容',replyList:[second]}
const item={id:7,userinfo:user,content:'原动态内容',commentNum:3,isExpand:true,commentList:[first,{...first,id:99,commentId:11,commentContent:'不应重复的子评论'}]}
const tested={...component,components:{replyItem:reply},created(){},mounted(){},beforeUnmount(){},data(){return{...component.data(),list:[item]}},methods:{...component.methods,getCommentList(){}}}
const root={children:[]};const app=renderer.createApp(tested,{type:0});app.config.globalProperties.$resource=()=>'/avatar.svg';app.config.globalProperties.$set=(o,k,v)=>o[k]=v
for(const n of ['u-divider','u-loading','u-loadmore','u-input','u-modal','u-mask','u-icon'])app.component(n,{render(){return Vue.h('stub')}})
const vm=app.mount(root);const flatten=n=>[n,...(n.children||[]).flatMap(flatten)]
let all=flatten(root),texts=all.map(n=>n.text||'').join('|')
for(const t of ['一级评论内容','二级回复内容','三级回复内容'])assert.ok(texts.includes(t),t)
assert.equal(texts.includes('不应重复的子评论'),false)
const events=all.filter(n=>n.props?.class==='iconItem'&&flatten(n).some(c=>c.props?.src?.includes('icon_02message')))
assert.equal(events.length,3)
for(const event of events){vm.showComment=false;await Vue.nextTick();event.props.onClick({stopPropagation(){}});await Vue.nextTick();assert.equal(vm.showComment,true,'一次评论点击不能双触发关闭');assert.equal(vm.publishingNotice,policy.notice)}
assert.equal(policyCalls,3)
for(const target of [vm,{publishingNotice:''}]){await (target===vm?component:edit).methods.loadPublishingPolicy.call(target);assert.equal(target.publishingNotice,policy.notice)}
policy={mode:'SUPPLIER',automaticAudit:false,notice:'第三方内容审核暂未启用'};await component.methods.loadPublishingPolicy.call(vm);assert.equal(vm.publishingNotice,policy.notice)
globalThis.__policy=()=>Promise.reject(Error('offline'));await component.methods.loadPublishingPolicy.call(vm);assert.equal(vm.publishingNotice,'发布策略暂不可用，请稍后重试')
app.unmount();console.log('PASS: actual Vue mounts three comment/reply levels, filters nested rows only inside loop, each comment event fires once; publish/comment display authoritative local/supplier/error policy without fake audit')
