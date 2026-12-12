import { beforeEach, describe, expect, it, vi } from 'vitest'
import platformRequest from '@/utils/request'
import { request } from './index'
vi.mock('@/utils/request', () => ({ default: vi.fn() }))
vi.mock('@/utils/auth', () => ({ getToken: () => 'test-token' }))
vi.mock('element-plus', () => ({ ElMessage: { error: vi.fn() } }))
beforeEach(() => platformRequest.mockReset())
describe('KnowFlow 对若依请求的协议适配', () => {
  it('旧ERP路径挂到业务前缀，保留原始业务体供已有unwrap读取', async () => {
    platformRequest.mockResolvedValue({ records: [{ id: 1 }] })
    expect(await request.get('/erp/products', { params: { pageNo: 2 } })).toEqual({ data: { records: [{ id: 1 }] } })
    expect(platformRequest).toHaveBeenCalledWith(expect.objectContaining({ url:'/knowflow/erp/products', params:{pageNo:2}, method:'get' }))
  })
  it('知识库前缀不重复，表单上传不强制JSON编码', async () => {
    platformRequest.mockResolvedValue({ id: 2 })
    const data = new FormData()
    data.append('kbId', '1')
    await request.post('/knowflow/documents/upload', data)
    const config = platformRequest.mock.calls[0][0]
    expect(config.url).toBe('/knowflow/documents/upload')
    expect(config.data).toBe(data)
    expect(config.headers['Content-Type']).toBeUndefined()
  })
  it('财务幂等信息保留，用户身份不由前端伪造', async () => {
    platformRequest.mockResolvedValue({ id: 3 })
    await request.post('/erp/finance/reconciliations', { amount: 12 })
    const headers = platformRequest.mock.calls[0][0].headers
    expect(headers['Idempotency-Key']).toBeTruthy()
    expect(headers['X-Request-Id']).toBeTruthy()
    expect(Object.keys(headers).some(name => name.startsWith('X-User'))).toBe(false)
  })
})
