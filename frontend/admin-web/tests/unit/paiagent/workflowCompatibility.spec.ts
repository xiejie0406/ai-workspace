// @vitest-environment node
import { describe, it, expect } from 'vitest'
import { normalizeWorkflowNodes, serializeWorkflowNodes } from '@/views/paiagent/utils/workflowNode'
import { getProviderFromNodeType, isLlmNodeType } from '@/views/paiagent/utils/provider'
describe('存量流程兼容',()=>{
 it('保存还原旧供应商类型、坐标和扩展字段',()=>{
  const original:any={id:'qwen-1',type:'qwen',position:{x:123,y:456},data:{prompt:'{{question}}',configId:3,inputParams:[{name:'question',type:'reference',referenceNode:'input-1.input'}],customField:{nested:true}}}
  const canvas=normalizeWorkflowNodes([original])
  expect(canvas[0]!.type).toBe('workflow')
  const saved=serializeWorkflowNodes(canvas)[0]!
  expect(saved.type).toBe('qwen')
  expect(saved.position).toEqual(original.position)
  expect(saved.data.customField).toEqual({nested:true})
  expect(saved.data.inputParams).toEqual(original.data.inputParams)
 })
 it('旧ReAct及供应商节点沿用模型配置界面',()=>{expect(isLlmNodeType('react_agent')).toBe(true);expect(getProviderFromNodeType('step')).toBe('step');expect(isLlmNodeType('image_generate')).toBe(false)})
})
