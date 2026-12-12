import request from '@/utils/request'
// 仅适配原业务调用签名，认证、错误和基础地址均沿用若依共享 request。
const call = (method: string, url: string, data?: unknown, config: Record<string, any> = {}): Promise<any> => request({ ...config, url, method, ...(method === 'get' ? { params: data } : { data }), headers: { ...config.headers } })
export default { get: (url: string, params?: any) => call('get', url, params), post: (url: string, data?: any, config?: any) => call('post', url, data, config), put: (url: string, data?: any) => call('put', url, data), delete: (url: string) => call('delete', url) }
