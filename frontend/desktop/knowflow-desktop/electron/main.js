const { app, BrowserWindow, dialog, shell } = require('electron')
const fs = require('node:fs')
const path = require('node:path')
const { readConfig, isExternalUrl } = require('./platform-config')

let mainWindow

// 若依持有后端生命周期、登录和权限；桌面壳不启动旧独立后端。
async function createWindow() {
  const configPath = path.join(app.getPath('userData'), 'desktop-config.json')
  let userConfig = {}
  if (fs.existsSync(configPath)) userConfig = JSON.parse(fs.readFileSync(configPath, 'utf8'))
  const config = readConfig(process.env, userConfig)
  mainWindow = new BrowserWindow({
    width: 1440, height: 920, minWidth: 1180, minHeight: 760,
    title: 'KnowFlow 企业智能体 · 若依', show: false,
    webPreferences: {
      contextIsolation: true, nodeIntegration: false, sandbox: true,
      preload: path.join(__dirname, 'preload.js'),
      additionalArguments: ['--erp-desktop-mode=ruoyi', `--erp-api-base-url=${encodeURIComponent(config.apiBaseUrl)}`]
    }
  })
  mainWindow.once('ready-to-show', () => mainWindow.show())
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (isExternalUrl(url)) shell.openExternal(url)
    return { action: 'deny' }
  })
  mainWindow.webContents.on('will-navigate', (event, url) => {
    try { if (new URL(url).origin !== new URL(config.webUrl).origin) event.preventDefault() }
    catch { event.preventDefault() }
  })
  await mainWindow.loadURL(config.webUrl)
}

function reportStartupError(error) {
  dialog.showErrorBox('KnowFlow 启动失败', `请核对若依网页地址与服务状态。\n${error.message}`)
  app.quit()
}

app.whenReady().then(createWindow).catch(reportStartupError)
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit() })
app.on('activate', () => {
  if (BrowserWindow.getAllWindows().length === 0) createWindow().catch(reportStartupError)
})
