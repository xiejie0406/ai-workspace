const fs = require('fs');
const os = require('os');
const path = require('path');
const { spawn } = require('child_process');

let browserProcess;

async function ensureBrowser(options) {
  const versionUrl = `http://127.0.0.1:${options.port}/json/version`;
  if (await isCdpAvailable(versionUrl)) {
    return { reused: true, port: options.port };
  }

  const executablePath = findBrowser(options.browser);
  if (!executablePath) {
    throw new Error('No Chrome or Edge executable found. Please install Chrome/Edge or set PRICE_BROWSER_PATH.');
  }

  fs.mkdirSync(options.userDataDir, { recursive: true });
  const args = [
    `--remote-debugging-port=${options.port}`,
    `--user-data-dir=${options.userDataDir}`,
    '--lang=zh-CN',
    '--accept-lang=zh-CN,zh;q=0.9,en;q=0.8',
    '--no-first-run',
    '--no-default-browser-check',
    '--disable-features=Translate',
    'about:blank'
  ];

  browserProcess = spawn(executablePath, args, {
    detached: false,
    stdio: 'ignore'
  });
  browserProcess.unref();

  await waitForCdp(versionUrl, 15000);
  return { reused: false, port: options.port, executablePath, userDataDir: options.userDataDir };
}

async function isCdpAvailable(url) {
  try {
    const response = await fetch(url);
    return response.ok;
  } catch (_error) {
    return false;
  }
}

async function waitForCdp(url, timeoutMs) {
  const startedAt = Date.now();
  while (Date.now() - startedAt < timeoutMs) {
    if (await isCdpAvailable(url)) {
      return;
    }
    await sleep(500);
  }
  throw new Error('Timed out waiting for browser CDP port');
}

function findBrowser(preferred) {
  if (process.env.PRICE_BROWSER_PATH && fs.existsSync(process.env.PRICE_BROWSER_PATH)) {
    return process.env.PRICE_BROWSER_PATH;
  }

  const localAppData = process.env.LOCALAPPDATA || path.join(os.homedir(), 'AppData', 'Local');
  const programFiles = process.env.PROGRAMFILES || 'C:\\Program Files';
  const programFilesX86 = process.env['PROGRAMFILES(X86)'] || 'C:\\Program Files (x86)';

  const candidates = [
    preferred === 'chrome' ? null : path.join(programFilesX86, 'Microsoft', 'Edge', 'Application', 'msedge.exe'),
    preferred === 'chrome' ? null : path.join(programFiles, 'Microsoft', 'Edge', 'Application', 'msedge.exe'),
    preferred === 'edge' ? null : path.join(programFiles, 'Google', 'Chrome', 'Application', 'chrome.exe'),
    preferred === 'edge' ? null : path.join(programFilesX86, 'Google', 'Chrome', 'Application', 'chrome.exe'),
    path.join(localAppData, 'Google', 'Chrome', 'Application', 'chrome.exe')
  ].filter(Boolean);

  return candidates.find((candidate) => fs.existsSync(candidate));
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function closeBrowser() {
  if (browserProcess && !browserProcess.killed) {
    browserProcess.kill();
  }
  browserProcess = null;
}

module.exports = { ensureBrowser, closeBrowser };
