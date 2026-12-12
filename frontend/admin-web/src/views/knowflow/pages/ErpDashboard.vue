<template>
  <section class="erp-dashboard">
    <header class="page-head">
      <div>
        <p class="eyebrow">ERP MVP</p>
        <h1>ERP 工作台</h1>
        <p class="subtitle">聚合商品、客户、报价、排产、库存和 AI 任务，所有数字都可追到明细页面。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Upload" @click="go('/knowflow/erp-ai/item')">AI 导入商品</el-button>
        <el-button :icon="MagicStick" @click="go('/knowflow/erp-ai/quote')">AI 识别 RFQ</el-button>
        <el-button :icon="User" plain @click="go('/knowflow/erp/customers', { action: 'new' })">新建客户</el-button>
        <el-button type="primary" :icon="Plus" @click="go('/knowflow/erp/quotes', { action: 'new' })">新建报价</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadOverview">刷新</el-button>
      </div>
    </header>

    <el-alert
      v-if="apiError"
      class="api-alert"
      type="error"
      show-icon
      :closable="false"
      title="ERP 首页接口不可用"
      :description="apiError"
    />

    <section class="metric-grid" v-loading="loading">
      <button
        v-for="metric in overview.metrics"
        :key="metric.key"
        class="metric-card"
        :class="metric.level"
        @click="openTarget(metric)"
      >
        <span>{{ metric.label }}</span>
        <strong>{{ formatNumber(metric.value) }}<em>{{ metric.unit }}</em></strong>
        <small>{{ metric.hint }}</small>
      </button>
    </section>

    <section class="work-grid">
      <div class="panel todo-panel">
        <div class="panel-title">
          <div>
            <strong>待处理事项</strong>
            <span>按业务页面继续处理</span>
          </div>
        </div>
        <button
          v-for="item in overview.todoItems"
          :key="item.key"
          class="todo-item"
          :class="item.priority"
          @click="openTarget(item)"
        >
          <div class="todo-main">
            <span>{{ item.type }}</span>
            <strong>{{ item.title }}</strong>
            <small>{{ item.description }}</small>
          </div>
          <div class="todo-count">
            <strong>{{ formatNumber(item.count) }}</strong>
            <em>项</em>
          </div>
        </button>
        <el-empty v-if="!loading && !overview.todoItems.length" description="暂无待处理事项" />
      </div>

      <div id="failed-ai" class="panel">
        <div class="panel-title">
          <div>
            <strong>最近 AI 任务</strong>
            <span>上传、解析、写入与失败记录</span>
          </div>
          <el-tag effect="light">真实接口</el-tag>
        </div>
        <el-table
          :data="overview.recentAiTasks"
          row-key="id"
          size="small"
          class="clickable-table"
          empty-text="暂无 AI 任务"
          @row-click="openTarget"
        >
          <el-table-column label="任务" min-width="150">
            <template #default="{ row }">
              <div class="main-cell">
                <strong>{{ row.taskNo }}</strong>
                <span>{{ row.taskType }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="96">
            <template #default="{ row }">
              <el-tag :type="aiStatusType(row.status)" effect="light">{{ row.statusLabel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="成功/失败" width="110" align="right">
            <template #default="{ row }">{{ row.successCount }} / {{ row.failedCount }}</template>
          </el-table-column>
          <el-table-column label="目标记录" min-width="130">
            <template #default="{ row }">
              <span>{{ row.targetNo || row.targetType || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="失败原因" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ row.failureReason || '-' }}</template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <section class="panel docs-panel">
      <div class="panel-title">
        <div>
          <strong>最近业务单据</strong>
          <span>报价、销售订单草稿与订单池记录</span>
        </div>
      </div>
      <div class="doc-list">
        <button
          v-for="doc in overview.recentBusinessDocs"
          :key="`${doc.docType}-${doc.id}`"
          class="doc-item"
          @click="openTarget(doc)"
        >
          <div>
            <span>{{ doc.docType }}</span>
            <strong>{{ doc.docNo }}</strong>
            <small>{{ doc.title }}<template v-if="doc.customerName"> / {{ doc.customerName }}</template></small>
          </div>
          <div class="doc-side">
            <el-tag effect="plain">{{ doc.statusLabel }}</el-tag>
            <em v-if="doc.amount">¥{{ formatNumber(doc.amount) }}</em>
          </div>
        </button>
      </div>
      <el-empty v-if="!loading && !overview.recentBusinessDocs.length" description="暂无最近业务单据" />
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  MagicStick,
  Plus,
  Refresh,
  Upload,
  User
} from '@element-plus/icons-vue'
import { getErpDashboardOverview } from '@/api/knowflow/erpDashboard.js'

const router = useRouter()
const loading = ref(false)
const apiError = ref('')
const overview = reactive({
  metrics: [],
  todoItems: [],
  recentAiTasks: [],
  recentBusinessDocs: [],
  refreshedAt: ''
})
onMounted(loadOverview)

async function loadOverview() {
  loading.value = true
  apiError.value = ''
  try {
    const data = await getErpDashboardOverview()
    overview.metrics = data.metrics || []
    overview.todoItems = data.todoItems || []
    overview.recentAiTasks = data.recentAiTasks || []
    overview.recentBusinessDocs = data.recentBusinessDocs || []
    overview.refreshedAt = data.refreshedAt || ''
  } catch (error) {
    console.warn('load erp dashboard failed', error)
    apiError.value = error?.response?.data?.message || '请确认后端服务和 ERP 数据库连接正常。'
    ElMessage.error('ERP 工作台加载失败')
  } finally {
    loading.value = false
  }
}

function openTarget(item) {
  if (!item?.targetPath) return
  go(item.targetPath, item.targetQuery || {})
}

function go(path, query = {}) {
  router.push({ path, query })
}

function formatNumber(value) {
  const number = Number(value || 0)
  return Number.isFinite(number) ? number.toLocaleString('zh-CN') : value
}

function aiStatusType(status) {
  const value = String(status || '').toLowerCase()
  if (['failed', 'parse_failed', 'import_failed'].includes(value)) return 'danger'
  if (['succeeded', 'parsed', 'completed', 'imported'].includes(value)) return 'success'
  if (['confirmed', 'manual_review'].includes(value)) return 'warning'
  return 'info'
}
</script>

<style scoped>
.erp-dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 20px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
  text-transform: uppercase;
}

h1 {
  margin: 0;
  color: #111827;
  font-size: 26px;
}

.subtitle {
  margin: 8px 0 0;
  color: #64748b;
}

.head-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.api-alert {
  border-radius: 8px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(132px, 1fr));
  gap: 12px;
}

.metric-card,
.todo-item,
.doc-item {
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.metric-card {
  min-height: 118px;
  padding: 16px;
}

.metric-card:hover,
.todo-item:hover,
.doc-item:hover {
  border-color: #0f766e;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.08);
}

.metric-card span,
.todo-main span,
.doc-item span {
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.metric-card strong {
  display: block;
  margin-top: 12px;
  color: #111827;
  font-size: 30px;
  line-height: 1;
}

.metric-card em {
  margin-left: 4px;
  color: #94a3b8;
  font-size: 13px;
  font-style: normal;
}

.metric-card small {
  display: block;
  margin-top: 10px;
  color: #64748b;
}

.metric-card.warning strong {
  color: #b45309;
}

.metric-card.danger strong {
  color: #b91c1c;
}

.work-grid {
  display: grid;
  grid-template-columns: minmax(320px, 0.85fr) minmax(520px, 1.15fr);
  gap: 16px;
}

.panel {
  padding: 16px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  display: block;
  color: #111827;
  font-size: 16px;
}

.panel-title span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.todo-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 82px;
  padding: 12px 14px;
}

.todo-main strong,
.doc-item strong {
  display: block;
  margin-top: 4px;
  color: #111827;
}

.todo-main small,
.doc-item small {
  display: block;
  margin-top: 4px;
  color: #64748b;
}

.todo-count {
  min-width: 72px;
  text-align: right;
}

.todo-count strong {
  color: #0f766e;
  font-size: 28px;
}

.todo-count em {
  margin-left: 3px;
  color: #94a3b8;
  font-style: normal;
}

.todo-item.high .todo-count strong {
  color: #b91c1c;
}

.todo-item.medium .todo-count strong {
  color: #b45309;
}

.clickable-table :deep(.el-table__row) {
  cursor: pointer;
}

.main-cell strong {
  display: block;
  color: #111827;
}

.main-cell span {
  color: #64748b;
  font-size: 12px;
}

.docs-panel {
  padding-bottom: 10px;
}

.doc-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: 10px;
}

.doc-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 78px;
  padding: 12px 14px;
}

.doc-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
}

.doc-side em {
  color: #334155;
  font-style: normal;
  font-weight: 800;
}

@media (max-width: 1180px) {
  .metric-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .work-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .page-head {
    flex-direction: column;
  }

  .head-actions {
    justify-content: flex-start;
  }

  .metric-grid,
  .doc-list {
    grid-template-columns: 1fr;
  }
}
</style>
