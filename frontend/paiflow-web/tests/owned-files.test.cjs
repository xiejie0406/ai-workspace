const { test }=require('node:test');const assert=require('node:assert/strict');const ts=require('typescript');const fs=require('node:fs');const path=require('node:path');const vm=require('node:vm');const loaded={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path.join(__dirname,'../src/utils/owned-files.ts'),'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports:loaded,Object,Error,SyntaxError,Blob});
const ref='paiflow-file:12345678-1234-1234-1234-123456789012';
function fixture(loader){let key='actor7-space42';let loads=0;const revoked=[];const value=new loaded.OwnedFileTransport(()=>({key,authorization:'Bearer unit',spaceId:'42',center:'/paiflow/legacy'}),async(id,scope)=>{loads++;return loader?loader(id,scope):new Blob(['image']);},()=>`blob:unit-${loads}`,url=>revoked.push(url));return {value,revoked,loads:()=>loads,setScope:k=>key=k};}
test('私有图片只将展示URL临时映射，保存恢复中心引用',async()=>{const f=fixture();const output=await f.value.hydrate({avatar:ref,promptText:ref});assert.equal(output.avatar,'blob:unit-1');assert.equal(output.promptText,ref);assert.deepEqual(f.value.normalize(output),{avatar:ref,promptText:ref});assert.equal(f.loads(),1);});
test('原JSON字符串背景配置也保持可显示和可持久保存',async()=>{const f=fixture();const output=await f.value.hydrate({advancedConfig:JSON.stringify({backgroundImage:ref})});assert.equal(JSON.parse(output.advancedConfig).backgroundImage,'blob:unit-1');assert.equal(JSON.parse(f.value.normalize(output).advancedConfig).backgroundImage,ref);});
test('同一私有对象多处显示只读一次',async()=>{const f=fixture();const output=await f.value.hydrate({avatar:ref,icon:ref});assert.equal(output.avatar,output.icon);assert.equal(f.loads(),1);});
test('空间切换撤销旧展示URL并拒绝保存旧blob',async()=>{const f=fixture();const result=await f.value.hydrate({avatar:ref});f.setScope('actor7-space43');assert.throws(()=>f.value.normalize(result));assert.deepEqual(f.revoked,['blob:unit-1']);});
test('切到另一空间再切回也不能交付旧异步读图',async()=>{let resolve;const f=fixture(()=>new Promise(r=>resolve=r));const pending=f.value.hydrate({avatar:ref});f.setScope('actor7-space43');f.value.normalize({});f.setScope('actor7-space42');f.value.normalize({});resolve(new Blob(['old']));await assert.rejects(pending);});

test('普通提示正文中的JSON示例不作为文件显示配置解析',async()=>{const f=fixture();const literal=JSON.stringify({url:ref});const output=await f.value.hydrate({promptText:literal});assert.equal(output.promptText,literal);assert.equal(f.loads(),0);});

test('文件请求回执不允许响应时才使用另一个身份或空间',()=>{const f=fixture();const ticket=f.value.ticket();assert.equal(f.value.accepts(ticket),true);f.value.invalidate();assert.equal(f.value.accepts(ticket),false);});

test('私有文件预览不无限保留大对象',async()=>{const f=fixture(()=>({size:21*1024*1024}));await assert.rejects(f.value.hydrate({avatar:ref}));});

test('没有显示引用转换的原请求对象及数组保持原引用',()=>{const f=fixture();const body={name:'original',inputs:[{name:'q'}],advancedConfig:'{ "url": "ordinary" }'};assert.equal(f.value.normalize(body),body);assert.equal(f.value.normalize(body.inputs),body.inputs);});

test('原移动端/桌面端背景字段从中心引用回读为显示URL',async()=>{const f=fixture();const body={appBackground:ref,pcBackground:ref};assert.equal(f.value.needsHydration(body),true);const result=await f.value.hydrate(body);assert.equal(result.appBackground,'blob:unit-1');assert.equal(result.pcBackground,'blob:unit-1');assert.deepEqual(f.value.normalize(result),body);});
test('切换作用域后拒绝保存原移动端/桌面端旧背景blob',async()=>{const f=fixture();const result=await f.value.hydrate({appBackground:ref,pcBackground:ref});f.setScope('actor8-space43');assert.throws(()=>f.value.normalize({appBackground:result.appBackground}));assert.throws(()=>f.value.normalize({pcBackground:result.pcBackground}));});
