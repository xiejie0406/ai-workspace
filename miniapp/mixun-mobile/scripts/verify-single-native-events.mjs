import assert from 'node:assert/strict'
import fs from 'node:fs'
import {createRequire}from'node:module'
const require=createRequire(import.meta.url),Vue=require('vue'),{parse}=require('@vue/compiler-sfc'),{baseParse,compile}=require('@vue/compiler-dom'),babel=require('@babel/parser')
const read=p=>fs.readFileSync(new URL('../'+p,import.meta.url),'utf8')
const changes=JSON.parse(fs.readFileSync(new URL('../../../.runtime/mixun-verification/click-tap-fixed.json',import.meta.url),'utf8'))
const renderer=Vue.createRenderer({createElement:type=>({type,props:{},children:[]}),createText:text=>({text}),createComment:text=>({text}),setText:(n,t)=>n.text=t,setElementText:(n,t)=>n.text=t,insert(n,p){p.children.push(n);n.parent=p},remove(){},parentNode:n=>n.parent,nextSibling:()=>null,patchProp(n,k,old,v){n.props[k]=v}})
function renderEvents(attrs,method,name){
 const render=new Function('Vue',compile('<view '+attrs+'></view>',{mode:'function',prefixIdentifiers:true,isNativeTag:()=>true,nodeTransforms:[n=>{for(const p of n.props||[])if(p.type===7&&p.name==='on'&&p.arg?.content==='tap')p.arg.content='click'}]}).code)(Vue)
 const root={children:[]},app=renderer.createApp({data:()=>({showCircleList:false,item:{id:1},val:'🙂',searchCon:'验收'}),methods:{[name]:method},render})
 const vm=app.mount(root),event={stopPropagation(){}};const clicks=root.children[0].props.onClick;for(const handler of Array.isArray(clicks)?clicks:[clicks])handler(event);app.unmount();return vm
}
for(const row of changes){
 const node=baseParse(row.originalElement,{onError(){}}).children.find(n=>n.type===1),directives=node.props.filter(p=>p.type===7&&p.name==='on'&&['click','tap'].includes(p.arg?.content))
 const attrs=directives.map(p=>p.loc.source).join(' '),name=row.expression.match(/^([\w$]+)/)[1]
 let count=0;renderEvents(attrs,()=>count++,name);assert.equal(count,2,'原等价双绑定在H5映射为两次事件')
 count=0;renderEvents(directives.filter(p=>p.arg.content==='click').map(p=>p.loc.source).join(' '),()=>count++,name);assert.equal(count,1)
 assert.ok(read(row.file).includes(directives.find(p=>p.arg.content==='click').loc.source))
}
const source=parse(read('pages/tabber/chat/circleChat.vue')).descriptor.script.content
let clean=source,imports=babel.parse(source,{sourceType:'module'}).program.body.filter(n=>n.type==='ImportDeclaration');for(const n of [...imports].reverse())clean=clean.slice(0,n.start)+clean.slice(n.end)
const names=[...new Set(imports.flatMap(n=>n.specifiers.map(s=>s.local.name)))];const prelude=names.map(n=>'const '+n+'='+(['mapGetters','mapState'].includes(n)?'()=>({})':'{}')+';').join('')
const circle=(await import('data:text/javascript;base64,'+Buffer.from(prelude+clean).toString('base64'))).default
const toggle=changes.find(r=>r.expression==='handleCircle()'&&r.file.endsWith('circleChat.vue'))
const oldAttrs=baseParse(toggle.originalElement,{onError(){}}).children[0].props.filter(p=>p.type===7&&p.name==='on').map(p=>p.loc.source).join(' ')
assert.equal(renderEvents(oldAttrs,circle.methods.handleCircle,'handleCircle').showCircleList,false)
assert.equal(renderEvents('@click.stop="handleCircle()"',circle.methods.handleCircle,'handleCircle').showCircleList,true)
let navigations=0;globalThis.uni={navigateTo(){navigations++}};for(const method of ['handleShare','likeList','handleSingle']){renderEvents('@click.stop="'+method+'()"',circle.methods[method],method);assert.equal(navigations,['handleShare','likeList','handleSingle'].indexOf(method)+1)}
console.log('PASS: all 18 original equivalent click/tap pairs reproduce double events; single bindings fire once; actual circle toggle stays open and share/high-like/single navigation each runs once')
