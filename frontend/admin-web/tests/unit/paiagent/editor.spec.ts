import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick } from 'vue'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import Editor from '@/views/paiagent/index.vue'
import { usePaiagentStore } from '@/store/modules/paiagent'
import { createWorkflow, getWorkflow, updateWorkflow } from '@/api/paiagent/workflow'
const routing=vi.hoisted(()=>({route:undefined as any}))
vi.mock('vue-router',async()=>{const {reactive}=await import('vue');routing.route=reactive({query:{id:'7'}});return {useRoute:()=>routing.route,useRouter:()=>({replace:vi.fn(async()=>{})}),onBeforeRouteLeave:vi.fn(),onBeforeRouteUpdate:vi.fn()}})
vi.mock('@/api/paiagent/workflow',()=>({getNodeTypes:vi.fn(async()=>({data:[]})),getWorkflow:vi.fn(),getWorkflows:vi.fn(),createWorkflow:vi.fn(),updateWorkflow:vi.fn(),deleteWorkflow:vi.fn()}))
vi.mock('@/api/paiagent/llmConfig',()=>({getAllConfigs:vi.fn(async()=>({data:[]}))}))
vi.mock('@/api/paiagent/knowledge',()=>({getKnowledgeBases:vi.fn(async()=>({data:[]}))}))
vi.mock('@/api/paiagent/mcpTools',()=>({getMcpTools:vi.fn(async()=>({data:[]}))}))
vi.mock('@/views/paiagent/components/FlowCanvas.vue',()=>({default:{template:'<div />'}}))
vi.mock('@/views/paiagent/components/DebugDrawer.vue',()=>({default:{template:'<div />'}}))
vi.mock('@/views/paiagent/components/NodeConfig.vue',()=>({default:{template:'<div />'}}))
vi.stubGlobal('ResizeObserver',class { observe(){} unobserve(){} disconnect(){} })
const flow=(id=7)=>({id,name:'已保存流程'+id,description:'测试',engineType:'dag',flowData:JSON.stringify({nodes:[{id:'input',type:'input',position:{x:10,y:20},data:{type:'input'}}],edges:[]}),createdAt:'',updatedAt:''})
const wrappers:ReturnType<typeof mount>[]=[]
beforeEach(()=>{routing.route.query.id='7';vi.mocked(getWorkflow).mockImplementation(async id=>({code:200,message:'ok',data:flow(id)}))})
afterEach(()=>{wrappers.splice(0).forEach(wrapper=>wrapper.unmount());vi.clearAllMocks()})
function editor(pinia=createPinia()){setActivePinia(pinia);const wrapper=mount(Editor,{global:{plugins:[pinia,ElementPlus],directives:{hasPermi:{mounted(){}}}}});wrappers.push(wrapper);return wrapper}
describe('工作流重开与异步保存',()=>{
 it('加载名称和引擎后仍保持已保存，允许运行',async()=>{
  const wrapper=editor();await flushPromises();const store=usePaiagentStore()
  expect(store.workflowId).toBe(7);expect(store.dirty).toBe(false)
  const button=wrapper.findAll('button').find(button=>button.text()==='运行 / 调试')!
  expect(button.attributes('disabled')).toBeUndefined()
 },30000)
 it('同页切换编号会重开新流程，迟到的旧请求不能覆盖',async()=>{
  editor();await flushPromises();let resolveOld!:(value:any)=>void
  vi.mocked(getWorkflow).mockImplementation(id=>id===8?new Promise(resolve=>resolveOld=resolve):Promise.resolve({code:200,message:'ok',data:flow(id)}))
  routing.route.query.id='8';await nextTick();routing.route.query.id='9';await flushPromises()
  const store=usePaiagentStore();expect(store.workflowId).toBe(9)
  resolveOld({code:200,message:'ok',data:flow(8)});await flushPromises();expect(store.workflowId).toBe(9)
 },30000)
 it('关闭页面后迟到的加载不得改写共享编辑状态',async()=>{
  let resolveLoad!:(value:any)=>void
  vi.mocked(getWorkflow).mockImplementation(()=>new Promise(resolve=>resolveLoad=resolve))
  const wrapper=editor();await flushPromises();const store=usePaiagentStore();wrapper.unmount()
  resolveLoad({code:200,message:'ok',data:flow()});await flushPromises()
  expect(store.workflowId).toBeUndefined()
 },30000)
 it.each([undefined,'404'])('重入编辑器先清旧上下文，菜单无id或恢复失败均不更新旧流：%s',async targetId=>{
  const pinia=createPinia(),first=editor(pinia);await flushPromises();const store=usePaiagentStore()
  expect(store.workflowId).toBe(7);first.unmount()
  routing.route.query.id=targetId
  if(targetId)vi.mocked(getWorkflow).mockRejectedValueOnce(new Error('流程不存在或无权限'))
  const second=editor(pinia);await flushPromises()
  expect(store.workflowId).toBeUndefined()
  expect(store.nodes.map(node=>node.id)).toEqual(['input-default','output-default'])
  expect(second.findAll('input').some(input=>(input.element as HTMLInputElement).value==='未命名工作流')).toBe(true)
  vi.mocked(createWorkflow).mockResolvedValueOnce({code:200,message:'ok',data:flow(10)})
  const save=second.findAll('button').find(button=>button.text()==='保存')!;await save.trigger('click');await flushPromises()
  expect(createWorkflow).toHaveBeenCalledTimes(1);expect(updateWorkflow).not.toHaveBeenCalled();expect(store.workflowId).toBe(10)
 },30000)
 it('保存请求期间继续编辑，保存完成后仍保留未保存状态',async()=>{
  const wrapper=editor();await flushPromises();const store=usePaiagentStore();let resolveSave!:(value:any)=>void
  vi.mocked(updateWorkflow).mockImplementation(()=>new Promise(resolve=>resolveSave=resolve))
  const button=wrapper.findAll('button').find(button=>button.text()==='保存')!;await button.trigger('click')
  store.nodes[0]!.data.label='请求发出后继续编辑';store.dirty=true
  resolveSave({code:200,message:'ok',data:flow()});await flushPromises()
  expect(store.dirty).toBe(true);expect(store.nodes[0]!.data.label).toBe('请求发出后继续编辑')
 },30000)
})
