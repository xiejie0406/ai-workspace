const webpack = require('webpack')

module.exports = {
  presets: [['@vue/app', {
    modules: Number(webpack.version.split('.')[0]) > 4 ? 'auto' : 'commonjs',
    useBuiltIns: process.env.UNI_PLATFORM === 'h5' ? 'usage' : 'entry'
  }]],
  plugins: process.env.UNI_PLATFORM === 'h5' ? [] : ['@babel/plugin-transform-runtime']
}
