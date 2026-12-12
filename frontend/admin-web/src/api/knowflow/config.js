// 网络入口沿用若依代理，不读取旧桌面配置或直连8123。
export const API_BASE_URL = `${String(import.meta.env.VITE_APP_BASE_API || '').replace(/\/$/, '')}/knowflow`
