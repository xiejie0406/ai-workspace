import { mount, flushPromises } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
const {webcrypto,createHash}=await vi.importActual<{webcrypto:Crypto;createHash:(algorithm:string)=>{update:(text:string)=>{digest:(encoding:'hex')=>string}}}>('node:crypto')
const mocks = vi.hoisted(() => ({request:vi.fn(),allowed:true}))
vi.mock('@/utils/request', () => ({default:mocks.request}))
vi.mock('@/utils/permission', () => ({checkPermi:() => mocks.allowed}))
import Registration from '../components/SkillRegistration.vue'
const Dialog = {props:['modelValue'],template:'<section v-if="modelValue"><slot/><footer><slot name="footer"/></footer></section>'}
function create() { return mount(Registration,{props:{directoryContextId:'9007199254740993'},global:{plugins:[ElementPlus],stubs:{ElDialog:Dialog}}}) }
async function prepare(w:ReturnType<typeof create>, content='---\nname: code-review\n---\n检查真实接口契约。') {
  await w.vm.open(); await flushPromises()
  await w.findAll('input')[0].setValue('code-review')
  await w.find('textarea').setValue(content)
  await vi.waitFor(() => expect(w.text()).toContain(createHash('sha256').update(content).digest('hex')))
  await w.find('input[type="checkbox"]').setValue(true)
}
function saveButton(w:ReturnType<typeof create>) { return w.findAll('button').find(b => b.text()==='保存并批准')! }
describe('Skill登记与中心保存请求契约', () => {
  beforeEach(() => {vi.stubGlobal('crypto',webcrypto); mocks.allowed=true; mocks.request.mockReset().mockResolvedValue({data:{id:'25',version:1}})})
  it('冻结完整正文SHA、目录、版本及幂等键，批准后才发原中心POST接口', async () => {
    const w=create(); await prepare(w)
    expect(mocks.request).not.toHaveBeenCalled()
    await saveButton(w).trigger('click'); await flushPromises()
    expect(mocks.request).toHaveBeenCalledTimes(1)
    const sent=mocks.request.mock.calls[0][0]
    expect(sent).toMatchObject({url:'/paicli/v1/skills',method:'post',headers:{'If-Match':'0',repeatSubmit:false},data:{directoryContextId:'9007199254740993',name:'code-review',scope:'PROJECT',enabled:true}})
    expect(sent.headers['Idempotency-Key']).toBeTruthy()
    expect(sent.data.sha256).toBe(createHash('sha256').update(sent.data.content).digest('hex'))
    expect(sent.data.manifestApproved).toBeUndefined(); expect(sent.data.trustHash).toBeUndefined()
    expect(w.emitted('saved')).toHaveLength(1); w.unmount()
  })
  it('批准后修改正文取消批准，未再次核对不能提交', async () => {
    const w=create(); await prepare(w); await w.find('textarea').setValue('新的正文')
    await vi.waitFor(() => expect(w.text()).toContain(createHash('sha256').update('新的正文').digest('hex')))
    expect((w.find('input[type="checkbox"]').element as HTMLInputElement).checked).toBe(false)
    expect(saveButton(w).attributes('disabled')).toBeDefined(); expect(mocks.request).not.toHaveBeenCalled(); w.unmount()
  })
  it('更新正文先取原文，保存CAS版本并保留已停用状态和资料', async () => {
    const prior={id:'22',version:7,name:'code-review',scope:'USER' as const,content:'原始正文',description:'描述',enabled:false,sha256:'a'.repeat(64),effective:false,references:{'references/a.md':'原附件'},referenceOverlay:{'references/b.md':'用户资料'}}
    mocks.request.mockImplementation(c => Promise.resolve({data:c.method==='get'?prior:{...prior,version:8}}))
    const w=create(); await w.vm.open(prior); await flushPromises()
    await vi.waitFor(() => expect(w.text()).toContain(createHash('sha256').update(prior.content).digest('hex')))
    await w.find('textarea').setValue('更新完整正文'); await vi.waitFor(() => expect(w.text()).toContain(createHash('sha256').update('更新完整正文').digest('hex')))
    await w.find('input[type="checkbox"]').setValue(true); await saveButton(w).trigger('click'); await flushPromises()
    const sent=mocks.request.mock.calls.find(([c])=>c.method==='post')![0]
    expect(sent.headers['If-Match']).toBe('7'); expect(sent.data).toMatchObject({id:'22',version:7,enabled:false,references:prior.references,referenceOverlay:prior.referenceOverlay})
    w.unmount()
  })
  it('真实接口拒绝时保留表单和错误，可重试相同冻结请求', async () => {
    mocks.request.mockRejectedValueOnce(new Error('版本已变化，请重新读取'))
    const w=create(); await prepare(w); await saveButton(w).trigger('click'); await flushPromises()
    expect(w.text()).toContain('版本已变化'); expect((w.find('textarea').element as HTMLTextAreaElement).value).toContain('检查真实接口契约')
    const first=mocks.request.mock.calls[0][0]; await saveButton(w).trigger('click'); await flushPromises()
    expect(mocks.request.mock.calls[1][0].headers['Idempotency-Key']).toBe(first.headers['Idempotency-Key']); w.unmount()
  })
  it('正文更新保留层级原开关，不把名称级关闭的投影写回原配置', async () => {
    const prior={id:'22',version:7,name:'code-review',scope:'USER' as const,content:'---\nname: code-review\n---\n原文',description:'',enabled:false,configuredEnabled:true,nameDisabled:true,sha256:'a'.repeat(64),effective:false}
    mocks.request.mockImplementation(c=>Promise.resolve({data:c.method==='get'?prior:{...prior,version:8}}))
    const w=create(); await w.vm.open(prior); await flushPromises()
    await vi.waitFor(()=>expect(w.text()).toContain(createHash('sha256').update(prior.content).digest('hex')))
    await w.find('input[type="checkbox"]').setValue(true); await saveButton(w).trigger('click'); await flushPromises()
    expect(mocks.request.mock.calls.find(([c])=>c.method==='post')![0].data.enabled).toBe(true); w.unmount()
  })
  it('权限或目录变化后不能提交旧批准', async () => {
    const w=create(); await prepare(w); mocks.allowed=false
    await saveButton(w).trigger('click'); await flushPromises(); expect(mocks.request).not.toHaveBeenCalled()
    mocks.allowed=true; await w.setProps({directoryContextId:'9007199254740995'}); await flushPromises()
    expect(w.find('textarea').exists()).toBe(false); expect(mocks.request).not.toHaveBeenCalled(); w.unmount()
  })
})
