// 隔离组件技术验证，不登录平台、不调用真实业务服务。
import {createServer} from 'vite'
import vue from '@vitejs/plugin-vue'
import {chromium} from '@playwright/test'
import {fileURLToPath} from 'node:url'
import path from 'node:path'
import fs from 'node:fs/promises'
import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..'), workspace=path.resolve(root,'../..')
const output=path.join(workspace,'文档/项目/PaiCLI智能编码项目/证据/2026-12-06-全功能代码链路核对'), figures=path.join(workspace,'文档/项目/PaiCLI智能编码项目/图稿')
await fs.mkdir(figures,{recursive:true})
await fs.mkdir(output,{recursive:true})
let requestBody,fail=false
const plugin={name:'isolated-skill-fixture',resolveId(id){if(id.startsWith('fixture:'))return '\0'+id},load(id){
 if(id==='\0fixture:permission')return 'export const checkPermi=()=>true'
 if(id==='\0fixture:request')return `export default async c=>{const r=await fetch(c.url,{method:c.method,headers:{'Content-Type':'application/json',...c.headers},body:JSON.stringify(c.data)});const d=await r.json();if(!r.ok)throw new Error(d.msg);return d}`
},configureServer(server){server.middlewares.use(async(req,res,next)=>{
 if(req.url==='/paicli/v1/skills'&&req.method==='POST'){let text='';for await(const chunk of req)text+=chunk;requestBody=JSON.parse(text);res.setHeader('Content-Type','application/json');res.statusCode=fail?409:200;res.end(JSON.stringify(fail?{code:409,msg:'版本已变化，请重新读取正文后批准'}:{code:200,data:{id:'25',version:1}}));return}
 if(req.url==='/'){res.setHeader('Content-Type','text/html; charset=utf-8');const html=`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><title>Skill登记界面技术检查</title><style>body{font-family:Arial,"Microsoft YaHei",sans-serif;background:#f5f7fa;padding:24px}.pc-dialog{max-width:calc(100vw - 32px)}</style><div id="app"></div><script type="module">import{createApp,ref,h}from'vue';import ElementPlus from'element-plus';import'element-plus/dist/index.css';import SkillRegistration from'/src/views/paicli/components/SkillRegistration.vue';createApp({setup(){const form=ref(null);return()=>h('main',[h('h1','模型与设置 · Skills'),h('p','隔离组件技术检查，非生产数据与业务验收'),h('button',{onClick:()=>form.value.open()},'登记 Skill'),h(SkillRegistration,{ref:form,directoryContextId:'7'})])}}).use(ElementPlus).mount('#app')</script></html>`;res.end(await server.transformIndexHtml('/',html));return}next()
})}}
const server=await createServer({configFile:false,root,cacheDir:path.join(root,'node_modules/.vite-paicli-skill-fixture'),plugins:[plugin,vue()],optimizeDeps:{entries:[],include:['vue','element-plus']},resolve:{alias:[{find:'@/utils/permission',replacement:'fixture:permission'},{find:'@/utils/request',replacement:'fixture:request'},{find:'@',replacement:path.join(root,'src')}]},server:{host:'127.0.0.1',port:0}})
let browser,page
const errors=[],requestErrors=[]
try{
 await server.listen();browser=await chromium.launch({headless:true,executablePath:process.env.PAICLI_BROWSER_EXECUTABLE});page=await browser.newPage({viewport:{width:1280,height:1000}});page.on('pageerror',e=>{errors.push(String(e));console.error('PAGEERROR:',e)});page.on('requestfailed',r=>requestErrors.push({url:r.url(),error:r.failure()?.errorText}))
 console.log('Fixture ready:',server.httpServer.address().port);page.setDefaultTimeout(15000);page.setDefaultNavigationTimeout(30000);await page.goto(`http://127.0.0.1:${server.httpServer.address().port}`,{waitUntil:'domcontentloaded'});await page.getByRole('button',{name:'登记 Skill',exact:true}).click();console.log('Actual Skill component mounted');const dialog=page.getByRole('dialog'),fields=dialog.locator('input:not([type="checkbox"])')
 await fields.nth(0).fill('contract-review');await fields.nth(1).fill('检查真实接口和权限边界');const body='---\nname: contract-review\ndescription: 检查真实接口\n---\n执行前核对权限与业务结果。'
 await dialog.locator('textarea').fill(body);await dialog.locator('code').filter({hasText:/^[a-f0-9]{64}$/}).waitFor();assert.equal(await dialog.getByRole('button',{name:'保存并批准'}).isDisabled(),true)
 await dialog.getByText('已核对本次全文和来源，批准以上摘要',{exact:true}).click();assert.equal(await dialog.getByRole('checkbox').isChecked(),true);await page.screenshot({path:path.join(figures,'Skill登记界面.png'),timeout:15000,fullPage:true,animations:'disabled'})
 fail=true;await dialog.getByRole('button',{name:'保存并批准'}).click();await dialog.getByRole('alert').filter({hasText:'版本已变化'}).waitFor();assert.equal(await dialog.locator('textarea').inputValue(),body);assert.equal(requestBody.directoryContextId,'7');assert.equal(requestBody.sha256,await dialog.locator('code').textContent());assert.equal(requestBody.sha256,createHash('sha256').update(body,'utf8').digest('hex'))
 await page.screenshot({path:path.join(output,'九项修复-Skill登记错误保留.png'),timeout:15000,fullPage:true,animations:'disabled'});fail=false;await dialog.getByRole('button',{name:'保存并批准'}).click();await dialog.waitFor({state:'hidden'})
 await page.setViewportSize({width:800,height:900});await page.getByRole('button',{name:'登记 Skill',exact:true}).click();await dialog.waitFor();assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth),false);assert.deepEqual(errors,[]);await page.screenshot({path:path.join(output,'九项修复-Skill登记窄屏.png'),timeout:15000,fullPage:true,animations:'disabled'})
 const sources=await Promise.all(['tests/paicli-skill-registration.browser.mjs','src/views/paicli/components/SkillRegistration.vue','src/api/paicli/connections.ts'].map(async file=>({file,sha256:createHash('sha256').update(await fs.readFile(path.join(root,file))).digest('hex')})))
 await fs.writeFile(path.join(output,'九项修复-Skill浏览器检查.json'),JSON.stringify({date:'2026-12-06',scope:'隔离Vue组件及实际API封装，HTTP响应为技术夹具，不证明生产业务',browser:browser.version(),executablePath:process.env.PAICLI_BROWSER_EXECUTABLE,passed:['实际表单及ElementPlus渲染','未确认摘要不能保存','API封装发送目录与SHA','HTTP409保留正文和错误','重试成功关闭','800px无横向溢出'],pageErrors:errors,requestErrors,sources,fixtureRepairs:['HTML经过Vite transformIndexHtml解析bare imports','点击用户可见ElementPlus确认文字后断言checkbox状态，不强制点击隐藏input'],artifacts:['图稿/Skill登记界面.png','证据/2026-12-06-全功能代码链路核对/九项修复-Skill登记错误保留.png','证据/2026-12-06-全功能代码链路核对/九项修复-Skill登记窄屏.png'],capturedRequest:{directoryContextId:requestBody.directoryContextId,name:requestBody.name,sha256:requestBody.sha256}},null,2));console.log('Skill浏览器技术检查通过（6项）；图片与JSON已保存。')
}catch(error){console.error('Skill fixture failed:',error);await fs.writeFile(path.join(output,'九项修复-Skill浏览器失败.json'),JSON.stringify({scope:'隔离组件技术夹具失败诊断，非业务验收',error:String(error),pageErrors:errors,requestErrors},null,2));if(page)await page.screenshot({path:path.join(output,'九项修复-Skill浏览器失败.png'),timeout:15000,fullPage:true}).catch(()=>{});throw error
}finally{await browser?.close();await server.close()}
