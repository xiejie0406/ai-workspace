import { mount, flushPromises } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import Models from '@/views/paiagent/models.vue'
const api=vi.hoisted(()=>({getAllConfigs:vi.fn(async()=>({data:[{id:1,provider:'openai',configName:'测试模型',model:'test-model',secretRef:'ai.paiagent.test'}]})),saveConfig:vi.fn(),deleteConfig:vi.fn(),setDefaultConfig:vi.fn()}))
vi.mock('@/api/paiagent/llmConfig',()=>api)
vi.stubGlobal('ResizeObserver',class { observe(){} unobserve(){} disconnect(){} })
// 迁移原 test_llm_config.py：验证模型列表、配置入口、实际对话框及新增按钮，脱离旧登录/Ant选择器。
describe('模型配置界面',()=>{
 it('在若依身份前提下显示配置并打开模型能力表单',async()=>{
  const wrapper=mount(Models,{attachTo:document.body,global:{plugins:[ElementPlus],directives:{hasPermi:{mounted(){}}}}})
  await flushPromises()
  expect(api.getAllConfigs).toHaveBeenCalledOnce()
  expect(wrapper.text()).toContain('测试模型')
  const add=wrapper.findAll('button').find(button=>button.text()==='新增模型配置')!
  expect(add.exists()).toBe(true)
  await add.trigger('click');await flushPromises()
  expect(document.body.textContent).toContain('模型与能力配置')
  expect(document.body.textContent).toContain('托管凭据引用')
  expect(document.body.textContent).toContain('语音模型')
  expect(document.querySelector('input[type=password]')).toBeNull()
  wrapper.unmount()
 },30000)
})
