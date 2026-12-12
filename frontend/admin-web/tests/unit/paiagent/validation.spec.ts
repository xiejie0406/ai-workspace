// @vitest-environment node
import { describe, expect, it } from 'vitest'
import { validateWorkflowNodes } from '@/views/paiagent/utils/workflowValidation'
describe('迁入编辑器的参数校验',()=>{
 it('拒绝未配置模型和模板未定义引用',()=>{expect(validateWorkflowNodes([{id:'llm',data:{type:'llm',prompt:'{{question}}'}}])).toEqual(expect.arrayContaining([expect.stringContaining('未定义参数 question'),expect.stringContaining('已授权模型配置')]))})
 it('允许已声明参数和授权模型，保留固定值零',()=>{expect(validateWorkflowNodes([{id:'llm',data:{type:'llm',configId:1,prompt:'{{count}}',inputParams:[{name:'count',type:'input',value:0}]}}])).toEqual([])})
})
