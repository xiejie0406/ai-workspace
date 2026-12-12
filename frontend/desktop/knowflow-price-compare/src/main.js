const { app, BrowserWindow, ipcMain } = require('electron');
const path = require('path');
const fs = require('fs');
const { createControlServer } = require('./localServer');
const { PriceCompareService } = require('./priceCompareService');
const { closeBrowser } = require('./cdp/browserLauncher');

let mainWindow;
let controlServer;
const runtimeLogPath = path.join(process.cwd(), 'desktop-runtime.log');

function log(message) {
  try {
    fs.appendFileSync(runtimeLogPath, `[${new Date().toISOString()}] ${message}\n`, { encoding: 'utf8' });
  } catch (_error) {
    // ignore logging failures
  }
}

const service = new PriceCompareService({
  port: Number(process.env.PRICE_CDP_PORT || 9223),
  browser: process.env.PRICE_BROWSER || 'chrome',
  userDataDir: process.env.PRICE_BROWSER_PROFILE || path.join(app.getPath('userData'), 'browser-profile')
});

function createWindow() {
  log('Creating main window');
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 1120,
    minHeight: 720,
    title: '1688 / 淘宝 比价 Agent',
    show: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });

  mainWindow.on('closed', () => {
    log('Main window closed');
    mainWindow = null;
  });

  mainWindow.loadFile(path.join(__dirname, 'renderer', 'index.html')).catch((error) => {
    log(`Failed to load renderer: ${error.stack || error.message || error}`);
  });
}

app.whenReady().then(() => {
  log('App ready');
  createWindow();
  if (process.env.PRICE_AGENT_ENABLED === 'true') controlServer = createControlServer(service, {
    host: '127.0.0.1',
    port: Number(process.env.PRICE_AGENT_PORT || 17388),
    token: process.env.PRICE_AGENT_TOKEN
  });

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) {
      log('App activate -> recreate window');
      createWindow();
    }
  });
}).catch((error) => {
  log(`App whenReady failed: ${error.stack || error.message || error}`);
});

ipcMain.handle('agent:health', async () => service.health());
ipcMain.handle('agent:compare', async (_event, request) => service.compare(request));
ipcMain.handle('agent:open-browser', async () => service.ensureBrowser());

app.on('window-all-closed', () => {
  log('Window all closed');
  if (controlServer) {
    controlServer.close();
  }
  closeBrowser();
  if (process.platform !== 'darwin') {
    app.quit();
  }
});

app.on('before-quit', () => {
  log('Before quit');
  if (controlServer) {
    controlServer.close();
  }
  closeBrowser();
});

process.on('uncaughtException', (error) => {
  log(`Uncaught exception: ${error.stack || error.message || error}`);
});

process.on('unhandledRejection', (error) => {
  log(`Unhandled rejection: ${error?.stack || error?.message || error}`);
});
