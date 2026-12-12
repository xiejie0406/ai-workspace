// @vitest-environment node
import { describe, expect, it } from 'vitest'
import { normalizeExecutionValue, outputMedia, restoreExecutionInput } from '@/views/paiagent/utils/outputValue'
import { referenceableParameters } from '@/views/paiagent/utils/workflowReferences'
describe('执行协议展示与引用候选',()=>{
 it('历史JSON与实时对象等价，媒体数组保留无扩展名URL的图片语义',()=>{
  const value=normalizeExecutionValue('{"imageUrls":["https://example.com/resource?id=1","https://example.com/resource?id=2"]}')
  expect(value.imageUrls.map((url:string)=>outputMedia(url,'imageUrls')?.kind)).toEqual(['image','image'])
  expect(restoreExecutionInput('{"input":"原始问题"}')).toBe('原始问题')
  expect(normalizeExecutionValue('普通文本')).toBe('普通文本')
  expect(outputMedia('javascript:alert(1)','imageUrl')).toBeUndefined()
 })
 it.each(['42','false','null',42,false,null])('纯文本或原始标量输入不丢失：%s',value=>{
  expect(restoreExecutionInput(value)).toBe(String(value))
 })
 it('只有缺失输入显示为空',()=>{expect(restoreExecutionInput(undefined)).toBe('')})
 it('只提供直接父节点，保留输入旧字段和旧供应商输出字段',()=>{
  const nodes=[{id:'input',data:{type:'input'}},{id:'qwen',data:{type:'qwen',outputParams:[{name:'answer'}]}},{id:'target',data:{type:'output'}}]
  const values=referenceableParameters('target',nodes,[{source:'input',target:'qwen'},{source:'qwen',target:'target'}]).map(row=>row.value)
  expect(values).toEqual(expect.arrayContaining(['qwen.answer','qwen.output','qwen.tokens']));expect(values).not.toContain('input.user_input')
  expect(referenceableParameters('qwen',nodes,[{source:'input',target:'qwen'}]).map(row=>row.value)).toContain('input.user_input')
 })
})
