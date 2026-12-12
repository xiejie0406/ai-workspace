const { contextBridge } = require('electron')

const readArg = (name, fallback = '') => {
  const prefix = `--${name}=`
  const raw = process.argv.find((arg) => arg.startsWith(prefix))
  if (!raw) {
    return fallback
  }
  return decodeURIComponent(raw.slice(prefix.length))
}

contextBridge.exposeInMainWorld('erpDesktopConfig', {
  isDesktop: true,
  mode: readArg('erp-desktop-mode', 'ruoyi'),
  apiBaseUrl: readArg('erp-api-base-url', ''),
  configPath: readArg('erp-config-path', ''),
  platform: process.platform
})
