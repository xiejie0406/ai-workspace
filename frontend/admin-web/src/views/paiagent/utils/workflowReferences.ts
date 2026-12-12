import { isLlmNodeType } from './provider'
/** 原协议只允许直接上游；包括旧供应商节点的默认输出及自定义映射。 */
export function referenceableParameters(nodeId: string, nodes: any[], edges: any[]) {
 const upstream = new Set(edges.filter(edge => edge.target === nodeId).map(edge => edge.source))
 const defaults: Record<string,string[]> = {
  input:['user_input','input'], react_agent:['output','finalAnswer','steps','tokens'],
  tts:['audioUrl','fileName','output'], web_search:['summary','results','citations','output'],
  web_fetch:['content','pages','citations','output'], memory_write:['memoryId','scope','stored'],
  memory_retrieve:['context','memories','citations','output'],
  knowledge_upsert:['knowledgeBaseId','contentId','chunkCount','indexed','output'],
  knowledge_retrieve:['context','chunks','citations','output'],
  image_generate:['imageUrl','imageUrls','prompt','output'],
  video_generate:['videoUrl','coverUrl','taskId','status','output'],
 }
 return nodes.filter(node => upstream.has(node.id)).flatMap(node => {
  const fields = (Array.isArray(node.data.outputParams) ? node.data.outputParams : []).map((param:any) => param.name).filter(Boolean)
  const fallback = defaults[node.data.type] || (isLlmNodeType(node.data.type) ? ['output','tokens'] : ['output'])
  return [...new Set<string>([...fields,...fallback])].map(field => ({label:`${node.data.label || node.id}.${field}`,value:`${node.id}.${field}`}))
 })
}
