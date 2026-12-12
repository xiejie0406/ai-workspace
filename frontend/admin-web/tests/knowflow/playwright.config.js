import { defineConfig } from '@playwright/test'

// 独立显式入口，不继承其他项目webServer，不自动启动任何服务。
export default defineConfig({
  testDir: '.',
  testMatch: 'finance-source.spec.js',
  outputDir: '../../node_modules/.cache/knowflow-finance-e2e',
  reporter: [['list']],
  workers: 1,
  timeout: 120000,
  expect: { timeout: 10000 },
  use: { baseURL: process.env.KNOWFLOW_E2E_BASE_URL || 'http://127.0.0.1', trace: 'off' }
})
