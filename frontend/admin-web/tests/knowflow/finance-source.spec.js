import { test, expect } from '@playwright/test'

// 原财务验收草稿完整迁入；尚未执行历史业务测试。
// 场景会生成草稿并确认核销，运行前必须准备授权环境与隔离样本。
const baseURL = process.env.KNOWFLOW_E2E_BASE_URL || ''
const token = process.env.KNOWFLOW_E2E_TOKEN || ''
const allowWrites = process.env.KNOWFLOW_E2E_ALLOW_WRITES === 'true'

test.skip(!baseURL || !token || !allowWrites,
  '需显式配置若依URL、登录令牌及已授权财务业务写入；本次仅迁移与静态检查')

test.beforeEach(async ({ context }) => {
  // 对应若依utils/auth的Admin-Token；页面API继续走共享request。
  // Cookie限定到目标站点，不向外部图片等资源统一附加Authorization。
  const origin = new URL(baseURL).origin
  await context.addCookies([{ name: 'Admin-Token', value: token, url: origin, secure: origin.startsWith('https:'), sameSite: 'Lax' }])
})

test('finance reconciliation acceptance flow', async ({ page }) => {
  await page.goto('/knowflow/erp/finance')
  await expect(page.getByText('应收应付与核销工作台')).toBeVisible()

  await page.getByText('收付款匹配').click()
  await page.getByRole('button', { name: '智能匹配' }).click()
  await expect(page.getByText('推荐单据')).toBeVisible()

  await page.getByRole('button', { name: '生成核销草稿' }).click()
  await page.getByText('核销草稿').click()
  await expect(page.getByText('核销单号')).toBeVisible()

  await page.getByRole('button', { name: '确认核销' }).click()
  await expect(page.getByText(/已人工确认|需要审批/)).toBeVisible()
})
