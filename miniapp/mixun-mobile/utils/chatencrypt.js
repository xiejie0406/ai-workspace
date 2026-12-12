// 目标本地服务使用明文 JSON 合同；不再携带原固定 AES 协议密钥。
// 导出名称保留以兼容既有页面调用，传输安全由部署后的 HTTPS/WSS 负责。
export const aesEncrypt = value => String(value ?? '')
export const aesDecrypt = value => String(value ?? '')
