<template>
  <section class="ai-task-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">ERP AI Operations</p>
        <h1>AI 任务中心</h1>
        <p class="subtitle">聚合商品导入和 RFQ 识别过程，追踪 AI 结果写入到了哪里。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadTasks">刷新</el-button>
      </div>
    </header>

    <section class="task-board">
      <div class="task-toolbar">
        <el-tabs v-model="activeTab" @tab-change="changeTab">
          <el-tab-pane label="全部任务" name="all" />
          <el-tab-pane label="商品导入" name="product_import" />
          <el-tab-pane label="RFQ 识别" name="rfq_parse" />
          <el-tab-pane label="失败任务" name="failed" />
          <el-tab-pane label="审计日志" name="audit" />
        </el-tabs>
        <KfListFilterBar @search="loadTasks" @reset="resetFilters">
          <el-select v-if="activeTab !== 'audit'" v-model="statusFilter" clearable placeholder="状态" @change="loadTasks">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-input v-model="keyword" :prefix-icon="Search" clearable placeholder="搜索任务号、文件、目标记录" />
        </KfListFilterBar>
      </div>

      <KfPaginatedTable
        v-if="activeTab !== 'audit'"
        v-loading="loading"
        :data="visibleTasks"
        row-key="taskKey"
        class="task-table"
        empty-text="暂无 AI 任务记录"
        @row-click="openDetail"
      >
        <el-table-column label="任务号" min-width="150">
          <template #default="{ row }">
            <div class="task-no">{{ row.taskNo }}</div>
            <span class="muted">{{ row.businessModule }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag effect="plain" :type="row.taskType === 'product_import' ? 'primary' : 'success'">
              {{ row.taskTypeLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源文件" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div>{{ row.sourceFile || '-' }}</div>
            <span class="muted">{{ row.sourceFileType || 'unknown' }} · {{ fileSize(row.sourceFileSize) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusMeta(row.status).type" effect="light">
              {{ row.statusLabel || statusMeta(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="成功/失败" width="130" align="right">
          <template #default="{ row }">
            <strong class="success-count">{{ row.successCount || 0 }}</strong>
            <span class="split">/</span>
            <strong :class="{ 'fail-count': row.failedCount || row.errorCount }">{{ row.failedCount || row.errorCount || 0 }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="目标业务记录" min-width="190">
          <template #default="{ row }">
            <button class="target-link" :disabled="!row.targetUrl" @click.stop="goTarget(row)">
              <span>{{ row.targetName || '-' }}</span>
              <em>{{ row.targetCount || 0 }} 条</em>
            </button>
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人" width="110" />
        <el-table-column label="更新时间" width="160">
          <template #default="{ row }">{{ shortDate(row.updatedAt || row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openDetail(row)">查看</el-button>
            <el-button
              v-if="row.retryable || row.failedCount || row.errorCount"
              link
              type="warning"
              @click.stop="retryTask(row)"
            >
              重试
            </el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>

      <KfPaginatedTable
        v-else
        v-loading="auditLoading"
        :data="visibleAuditLogs"
        row-key="id"
        class="task-table"
        empty-text="暂无 AI 审计日志"
      >
        <el-table-column label="模块" width="120">
          <template #default="{ row }">{{ typeLabel(row.taskType) }}</template>
        </el-table-column>
        <el-table-column prop="action" label="动作" width="170" />
        <el-table-column prop="operatorName" label="操作人" width="130" />
        <el-table-column prop="afterText" label="数据摘要" min-width="260" show-overflow-tooltip />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ shortDate(row.createdAt) }}</template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" size="520px" :title="detailTitle">
      <div v-if="detail?.task" class="detail-panel">
        <div class="detail-summary">
          <el-tag :type="statusMeta(detail.task.status).type" effect="light">
            {{ detail.task.statusLabel }}
          </el-tag>
          <strong>{{ detail.task.taskTypeLabel }}</strong>
          <span>{{ detail.task.sourceFile }}</span>
        </div>

        <section class="detail-section">
          <h3>目标业务记录</h3>
          <button class="target-card" :disabled="!detail.task.targetUrl" @click="goTarget(detail.task)">
            <strong>{{ detail.task.targetName || '暂无目标记录' }}</strong>
            <span>{{ detail.task.targetCount || 0 }} 条业务记录</span>
          </button>
        </section>

        <section class="detail-section">
          <h3>来源文件</h3>
          <div v-if="detail.files?.length" class="file-list">
            <article v-for="file in detail.files" :key="file.fileId">
              <strong>{{ file.originalName }}</strong>
              <span>{{ file.fileType || 'unknown' }} · {{ fileSize(file.fileSize) }}</span>
              <el-tag size="small" :type="statusMeta(file.parseStatus).type" effect="light">{{ file.parseStatus }}</el-tag>
            </article>
          </div>
          <el-empty v-else description="暂无来源文件" />
        </section>

        <section v-if="hasError(detail.task) || detail.errors?.length" class="detail-section">
          <h3>失败原因</h3>
          <el-alert
            type="error"
            :closable="false"
            show-icon
            :title="detail.task.errorMessage || detail.errors?.[0] || '任务存在失败记录，请重试或进入业务页面核对'"
          />
          <el-button class="retry-button" type="warning" :loading="retrying" @click="retryTask(detail.task)">
            重试任务
          </el-button>
        </section>

        <section class="detail-section">
          <h3>审计日志</h3>
          <el-timeline v-if="detail.auditLogs?.length">
            <el-timeline-item
              v-for="log in detail.auditLogs"
              :key="log.id"
              :timestamp="shortDate(log.createdAt)"
            >
              <strong>{{ log.action }}</strong>
              <p>{{ log.afterText || log.beforeText || '已记录 AI 任务操作' }}</p>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无审计日志" />
        </section>
      </div>
    </el-drawer>
  </section>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import {
  getErpAiTaskAuditLogs,
  getErpAiTaskDetail,
  getErpAiTasks,
  retryErpAiTask
} from '@/api/knowflow/erpAiTasks.js'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const auditLoading = ref(false)
const retrying = ref(false)
const detailVisible = ref(false)
const activeTab = ref('all')
const statusFilter = ref('')
const keyword = ref('')
const tasks = ref([])
const summary = ref({})
const detail = ref(null)
const auditLogs = ref([])

const statusOptions = [
  { label: '草稿', value: 'draft' },
  { label: '解析中', value: 'parsing' },
  { label: '校验中', value: 'validating' },
  { label: '已确认', value: 'confirmed' },
  { label: '已写入', value: 'imported' },
  { label: '失败', value: 'failed' }
]

const metrics = computed(() => [
  { label: '全部任务', value: summary.value.total || tasks.value.length, hint: 'AI 操作过程' },
  { label: '商品导入', value: summary.value.productImport || 0, hint: '写入商品资料' },
  { label: 'RFQ 识别', value: summary.value.rfqParse || 0, hint: '生成报价草稿' },
  { label: '失败任务', value: summary.value.failed || 0, hint: '需处理或重试' }
])

const visibleTasks = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  if (!key) return tasks.value
  return tasks.value.filter(item => [
    item.taskNo,
    item.taskTypeLabel,
    item.sourceFile,
    item.targetName,
    item.errorMessage
  ].some(value => String(value || '').toLowerCase().includes(key)))
})

const visibleAuditLogs = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  if (!key) return auditLogs.value
  return auditLogs.value.filter(item => [
    typeLabel(item.taskType),
    item.action,
    item.operatorName,
    item.afterText
  ].some(value => String(value || '').toLowerCase().includes(key)))
})

const detailTitle = computed(() => {
  const task = detail.value?.task
  return task ? `${task.taskNo} · ${task.taskTypeLabel}` : 'AI 任务详情'
})

onMounted(() => {
  activeTab.value = routeTaskTab()
  loadTasks()
})

watch(
  () => route.meta.taskTab,
  () => {
    const nextTab = routeTaskTab()
    if (nextTab === activeTab.value) return
    activeTab.value = nextTab
    loadTasks()
  }
)

function changeTab(tab) {
  const target = tabPath(tab)
  if (target && target !== route.path) {
    router.push(target)
    return
  }
  loadTasks()
}

function resetFilters() {
  statusFilter.value = ''
  keyword.value = ''
  loadTasks()
}

async function loadTasks() {
  if (activeTab.value === 'audit') {
    await loadAuditLogs()
    return
  }
  loading.value = true
  try {
    const params = {
      taskType: ['product_import', 'rfq_parse'].includes(activeTab.value) ? activeTab.value : undefined,
      status: statusFilter.value || undefined,
      failedOnly: activeTab.value === 'failed' || undefined
    }
    const data = await getErpAiTasks(params)
    tasks.value = (data.tasks || []).map(item => ({
      ...item,
      taskKey: `${item.taskType}-${item.taskId}`
    }))
    summary.value = data.summary || {}
  } catch (error) {
    console.warn('load ai tasks failed', error)
    ElMessage.error('AI 任务中心加载失败，请确认后端服务和 ERP 数据库')
  } finally {
    loading.value = false
  }
}

function routeTaskTab() {
  return route.meta.taskTab || 'all'
}

function tabPath(tab) {
  const map = {
    all: '/knowflow/erp/ai-tasks/all',
    product_import: '/knowflow/erp/ai-tasks/product-imports',
    rfq_parse: '/knowflow/erp/ai-tasks/rfq',
    failed: '/knowflow/erp/ai-tasks/failures',
    audit: '/knowflow/erp/ai-tasks/audit'
  }
  return map[tab]
}

async function loadAuditLogs() {
  auditLoading.value = true
  try {
    auditLogs.value = await getErpAiTaskAuditLogs()
  } catch (error) {
    console.warn('load ai task audit logs failed', error)
    ElMessage.error('审计日志加载失败')
  } finally {
    auditLoading.value = false
  }
}

async function openDetail(row) {
  detailVisible.value = true
  try {
    detail.value = await getErpAiTaskDetail({ taskType: row.taskType, taskId: row.taskId })
  } catch (error) {
    console.warn('load ai task detail failed', error)
    ElMessage.error('任务详情加载失败')
  }
}

async function retryTask(row) {
  retrying.value = true
  try {
    const result = await retryErpAiTask({ taskType: row.taskType, taskId: row.taskId })
    detail.value = result.detail || detail.value
    ElMessage.success(result.message || '已提交重试')
    await loadTasks()
  } catch (error) {
    console.warn('retry ai task failed', error)
    ElMessage.error(error?.response?.data?.message || '重试失败，请进入对应业务页面处理')
  } finally {
    retrying.value = false
  }
}

function goTarget(row) {
  if (!row.targetUrl) return
  router.push(row.targetUrl)
}

function hasError(task) {
  return task?.retryable || task?.failedCount > 0 || task?.errorCount > 0 || !!task?.errorMessage
}

function statusMeta(status) {
  const map = {
    draft: ['草稿', 'info'],
    pending: ['待处理', 'warning'],
    retry_pending: ['待重试', 'warning'],
    parsing: ['解析中', 'primary'],
    validating: ['校验中', 'warning'],
    validated: ['已校验', 'primary'],
    confirmed: ['已确认', 'success'],
    imported: ['已写入', 'success'],
    parsed: ['已解析', 'success'],
    failed: ['失败', 'danger'],
    parse_failed: ['失败', 'danger'],
    ocr_required: ['待 OCR', 'warning']
  }
  const item = map[status] || [status || '未知', 'info']
  return { label: item[0], type: item[1] }
}

function typeLabel(taskType) {
  return taskType === 'product_import' ? '商品导入' : taskType === 'rfq_parse' ? 'RFQ 识别' : taskType || '-'
}

function fileSize(value) {
  const size = Number(value || 0)
  if (!size) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function shortDate(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.ai-task-page {
  color: #172033;
}

.page-head {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
  text-transform: uppercase;
}

h1,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 26px;
}

.subtitle {
  margin-top: 8px;
  color: #64748b;
  font-size: 14px;
}

.head-actions {
  display: flex;
  gap: 8px;
}

.task-board {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.muted,
.target-link em,
.target-card span,
.file-list span {
  color: #64748b;
  font-size: 12px;
  font-style: normal;
}

.task-board {
  padding: 14px;
}

.task-toolbar {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 10px;
}

.filters {
  display: flex;
  gap: 8px;
  width: min(520px, 46vw);
}

.task-table :deep(.el-table__row) {
  cursor: pointer;
}

.task-no {
  font-weight: 800;
}

.success-count {
  color: #0f766e;
}

.fail-count {
  color: #dc2626;
}

.split {
  margin: 0 4px;
  color: #94a3b8;
}

.target-link,
.target-card {
  display: grid;
  gap: 2px;
  width: 100%;
  padding: 0;
  color: #0f766e;
  text-align: left;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.target-link:disabled,
.target-card:disabled {
  color: #64748b;
  cursor: default;
}

.detail-panel {
  display: grid;
  gap: 16px;
}

.detail-summary,
.target-card,
.file-list article {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.detail-summary {
  display: grid;
  gap: 8px;
}

.detail-section {
  display: grid;
  gap: 10px;
}

.detail-section h3 {
  font-size: 15px;
}

.file-list {
  display: grid;
  gap: 8px;
}

.file-list article {
  display: grid;
  gap: 6px;
}

.retry-button {
  justify-self: start;
}

@media (max-width: 1100px) {
  .task-toolbar {
    grid-template-columns: 1fr;
  }

  .task-toolbar,
  .page-head {
    flex-direction: column;
  }

  .filters {
    width: 100%;
  }
}

@media (max-width: 720px) {
  .filters {
    grid-template-columns: 1fr;
  }

  .filters {
    display: grid;
  }
}
</style>
