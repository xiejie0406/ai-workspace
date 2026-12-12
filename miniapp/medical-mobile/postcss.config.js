const path = require('node:path')

// DCloud 官方 Vue 2 preset 的路径解析及平台 PostCSS 插件。
module.exports = {
  plugins: [
    require('postcss-import')({
      resolve(id) {
        if (id.startsWith('~@/')) return path.resolve(process.env.UNI_INPUT_DIR, id.slice(3))
        if (id.startsWith('@/')) return path.resolve(process.env.UNI_INPUT_DIR, id.slice(2))
        if (id.startsWith('/') && !id.startsWith('//')) return path.resolve(process.env.UNI_INPUT_DIR, id.slice(1))
        return id
      }
    }),
    require('autoprefixer')({ remove: process.env.UNI_PLATFORM !== 'h5' }),
    require('@dcloudio/vue-cli-plugin-uni/packages/postcss')
  ]
}
