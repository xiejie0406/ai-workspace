import { isLlmNodeType } from './provider'
/** 保存前的交互校验；服务端仍负责最终协议、权限及依赖校验。 */
export function validateWorkflowNodes(nodes: any[]): string[] {
 const problems: string[]=[]
 for(const node of nodes){
  const data=node.data || {}, label=data.label || node.id
  for(const key of ['inputParams',...(data.type==='output'?['outputParams']:[])]){
   for(const param of data[key] || []){
    if(!param.name)problems.push(`${label}：请填写参数名`)
    if(param.type==='reference' && !param.referenceNode)problems.push(`${label}：请选择参数“${param.name}”的上游引用`)
    if(param.type==='input' && (param.value===undefined || param.value===''))problems.push(`${label}：请填写参数“${param.name}”的固定值`)
   }
  }
  const parameters=new Set((data.type==='output'?data.outputParams || []:data.inputParams || []).map((param:any)=>param.name))
  const template=data.type==='output'?data.responseContent || '':isLlmNodeType(data.type)?data.prompt || '':''
  for(const match of template.matchAll(/\{\{(\w+)\}\}/g))if(!parameters.has(match[1]))problems.push(`${label}：模板引用未定义参数 ${match[1]}`)
  if(isLlmNodeType(data.type) && !data.prompt)problems.push(`${label}：请填写提示词`)
  if((isLlmNodeType(data.type)||['tts','vision_analyze','image_generate','video_generate'].includes(data.type)) && !data.configId)problems.push(`${label}：请选择已授权模型配置`)
  if(data.type==='tts' && data.provider==='step' && String(data.instruction || '').length>200)problems.push(`${label}：Step 语音指令不能超过200字符`)
 }
 return [...new Set(problems)]
}
