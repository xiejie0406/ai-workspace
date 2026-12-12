// 仅为本机开发代理；实际端口以工作区启动指南和迁移文档为准。
module.exports = {
  productionSourceMap: false,
  devServer: {
    host: '127.0.0.1',
    open: false,
    port: 18086,
    proxy: {
      '/api': {
        target: process.env.MEDICAL_BACKEND_URL || 'http://127.0.0.1:18103',
        changeOrigin: true,
        pathRewrite: { '^/api': '' }
      }
    }
  }
}
