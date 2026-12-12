// @vitest-environment node
import { afterEach, describe, expect, it, vi } from 'vitest'
import { executeWorkflowStream } from '@/api/paiagent/stream'
vi.mock('@/utils/auth',()=>({getToken:()=> 'platform-token'}))
afterEach(()=>vi.unstubAllGlobals())
describe('运行流协议',()=>{
 it('跨CRLF、UTF8分块并合并多data行，使用Header认证与POST正文',async()=>{
  const encoder=new TextEncoder(), bytes=encoder.encode('event: WORKFLOW_START\r\ndata: {"data":12}\r\n\r\nevent: NODE_PROGRESS\r\ndata: {"message":\r\ndata: "中文输出"}\r\n\r\nevent: WORKFLOW_COMPLETE\r\ndata: {"status":"SUCCESS"}\r\n\r\n')
  const fetchMock=vi.fn(async()=>new Response(new ReadableStream({start(controller){for(let index=0;index<bytes.length;index++)controller.enqueue(bytes.slice(index,index+1));controller.close()}}),{headers:{'content-type':'text/event-stream'}}))
  vi.stubGlobal('fetch',fetchMock)
  const events:any[]=[]
  await new Promise<void>((resolve,reject)=>{void executeWorkflowStream(3,'私有问题',event=>events.push(event),resolve,reject)})
  expect(events.map(event=>event.eventType)).toEqual(['WORKFLOW_START','NODE_PROGRESS','WORKFLOW_COMPLETE'])
  expect(events[1].message).toBe('中文输出')
  const [url,init]=fetchMock.mock.calls[0] as unknown as [string,RequestInit]
  expect(url).not.toContain('token=');expect(url).not.toContain('私有问题');expect(init.method).toBe('POST');expect(init.headers).toMatchObject({Authorization:'Bearer platform-token'});expect(JSON.parse(String(init.body))).toEqual({inputData:'私有问题'})
 })
 it('SSE命名ERROR优先于完成DTO，保留错误而不报告完成',async()=>{
  const payload={eventType:'WORKFLOW_COMPLETE',status:'FAILED',message:'工作流执行完成,总耗时0ms',data:'工具初始化失败'}
  vi.stubGlobal('fetch',vi.fn(async()=>new Response('event: ERROR\ndata: '+JSON.stringify(payload)+'\n\n',{headers:{'content-type':'text/event-stream'}})))
  const complete=vi.fn(),events:any[]=[]
  const error=await new Promise<Error>(resolve=>{void executeWorkflowStream(3,'',event=>events.push(event),complete,resolve)})
  expect(error.message).toBe('工具初始化失败');expect(complete).not.toHaveBeenCalled();expect(events[0].eventType).toBe('ERROR')
 })
 it('断流未收到完成事件时报告中断，不伪造成功',async()=>{
  vi.stubGlobal('fetch',vi.fn(async()=>new Response('event: NODE_START\ndata: {"nodeId":"n1"}\n\n',{headers:{'content-type':'text/event-stream'}})))
  const complete=vi.fn()
  const error=await new Promise<Error>(resolve=>{void executeWorkflowStream(3,'',()=>{},complete,resolve)})
  expect(error.message).toContain('连接中断');expect(complete).not.toHaveBeenCalled()
 })
})
