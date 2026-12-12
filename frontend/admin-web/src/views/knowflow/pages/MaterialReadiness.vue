<template>
  <div class="material-readiness-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产计划</span>
        <h1>齐套检查</h1>
        <p>围绕订单池检查商品资料、BOM、工艺路线、库存与资源风险，先解释为什么能排或不能排。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/planning')">返回订单池</el-button>
        <el-button type="primary" :icon="Refresh" :loading="loadingOrders" @click="loadOrders">刷新</el-button>
      </div>
    </header>

    <el-alert
      v-if="apiError"
      type="error"
      show-icon
      :closable="false"
      title="齐套检查接口不可用"
      :description="apiError"
    />

    <KfListFilterBar @search="loadOrders" @reset="resetFilters">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索订单号、客户、商品"
        clearable
        @keyup.enter="loadOrders"
        @clear="loadOrders"
      />
      <el-select v-model="filters.readiness" placeholder="齐套状态" clearable @change="loadOrders">
        <el-option label="可排产" value="可排产" />
        <el-option label="有风险" value="有风险" />
        <el-option label="阻塞" value="阻塞" />
        <el-option label="待齐套检查" value="待齐套检查" />
      </el-select>
      <el-select v-model="filters.priority" placeholder="优先级" clearable @change="loadOrders">
        <el-option label="急单" value="急单" />
        <el-option label="高" value="高" />
        <el-option label="普通" value="普通" />
      </el-select>
      <el-date-picker
        v-model="filters.dueRange"
        type="daterange"
        range-separator="至"
        start-placeholder="交期开始"
        end-placeholder="交期结束"
        value-format="YYYY-MM-DD"
        clearable
      />
    </KfListFilterBar>

    <section class="main-grid">
      <main class="panel">
        <div class="panel-title">
          <div>
            <strong>待检查订单</strong>
            <span>选择订单后执行齐套检查，检查结果会回写订单风险状态。</span>
          </div>
          <div class="panel-actions">
            <el-button @click="selectRiskOrders">选择风险订单</el-button>
            <el-button type="primary" :disabled="!selectedOrders.length" :loading="checking" @click="runReadinessCheck">
              执行齐套检查
            </el-button>
          </div>
        </div>

        <KfPaginatedTable
          ref="orderTableRef"
          :data="filteredOrders"
          v-loading="loadingOrders"
          row-key="id"
          height="460"
          size="small"
          border
          @selection-change="selectedOrders = $event"
        >
          <el-table-column type="selection" width="46" />
          <el-table-column prop="orderNo" label="订单号" min-width="120" fixed />
          <el-table-column prop="customer" label="客户" min-width="130" show-overflow-tooltip />
          <el-table-column prop="productName" label="商品" min-width="170" show-overflow-tooltip>
            <template #default="{ row }">
              <el-button link type="primary" @click="openProduct(row)">{{ row.productName || row.productCode || '-' }}</el-button>
            </template>
          </el-table-column>
          <el-table-column prop="qty" label="数量" width="90" />
          <el-table-column prop="dueDate" label="交期" width="112" />
          <el-table-column prop="priority" label="优先级" width="88">
            <template #default="{ row }">
              <el-tag :type="priorityTag(row.priority)">{{ row.priority || '-' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="readiness" label="齐套状态" width="112">
            <template #default="{ row }">
              <el-tag :type="readinessTag(row.readiness)">{{ row.readiness || '待检查' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="risk" label="当前风险" min-width="210" show-overflow-tooltip />
          <el-table-column label="修复入口" width="150" fixed="right">
            <template #default="{ row }">
              <el-dropdown v-if="row.issues?.length" trigger="click">
                <el-button link type="primary">查看修复</el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-for="issue in row.issues" :key="issue.key" @click="openIssue(issue)">
                      {{ issue.actionText || issue.title }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <el-tag v-else type="success" effect="light">资料齐套</el-tag>
            </template>
          </el-table-column>
        </KfPaginatedTable>
      </main>

      <aside class="panel result-panel">
        <div class="readiness-score" :class="readinessLevel">
          <span>检查结果</span>
          <strong>{{ readinessResult?.status || '待检查' }}</strong>
          <small>{{ readinessResult?.text || '请选择订单并执行齐套检查。' }}</small>
        </div>

        <div class="result-counts">
          <article>
            <span>已选</span>
            <strong>{{ readinessResult?.selectedCount ?? selectedOrders.length }}</strong>
          </article>
          <article>
            <span>可排</span>
            <strong>{{ readinessResult?.readyCount ?? '-' }}</strong>
          </article>
          <article>
            <span>风险</span>
            <strong>{{ readinessResult?.warningCount ?? '-' }}</strong>
          </article>
          <article>
            <span>阻断</span>
            <strong>{{ readinessResult?.blockedCount ?? '-' }}</strong>
          </article>
        </div>

        <div class="check-list">
          <article v-for="item in readinessResult?.checks || defaultChecks" :key="item.name" :class="item.level">
            <div>
              <strong>{{ item.name }}</strong>
              <span>{{ item.detail }}</span>
            </div>
            <em>{{ item.status }}</em>
          </article>
        </div>

        <div v-if="readinessResult?.aiExplanation" class="ai-explanation">
          <strong>AI 检查说明</strong>
          <p>{{ readinessResult.aiExplanation }}</p>
        </div>
      </aside>
    </section>

    <section class="panel">
      <div class="panel-title">
        <div>
          <strong>风险明细</strong>
          <span>阻断项和风险项必须先进入对应业务页面补齐，再回到本页重新检查。</span>
        </div>
      </div>
      <div v-if="riskRows.length" class="risk-grid">
        <article v-for="risk in riskRows" :key="risk.id" class="risk-card" :class="risk.level">
          <div>
            <strong>{{ risk.title }}</strong>
            <p>{{ risk.text }}</p>
            <small>{{ risk.suggestion }}</small>
          </div>
          <el-button link type="primary" @click="openRisk(risk)">去修复</el-button>
        </article>
      </div>
      <el-empty v-else description="暂无风险明细，执行齐套检查后会展示阻断项和修复建议。" />
    </section>

    <section class="panel">
      <div class="panel-title">
        <div>
          <strong>物料缺口明细</strong>
          <span>BOM 展开后的需求、可用、占用、在途和缺口，用于采购催料或库存修正。</span>
        </div>
        <el-button :disabled="!shortageItems.length" @click="router.push('/knowflow/erp/warehouse')">去库存台账</el-button>
      </div>
      <el-table :data="readinessResult?.materialItems || []" height="300" border size="small">
        <el-table-column prop="orderNo" label="订单" width="120" />
        <el-table-column prop="productCode" label="成品编码" width="130" />
        <el-table-column prop="materialCode" label="物料编码" width="130" />
        <el-table-column prop="materialName" label="物料名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="requiredQty" label="需求" width="90" />
        <el-table-column prop="availableQty" label="可用" width="90" />
        <el-table-column prop="lockedQty" label="占用" width="90" />
        <el-table-column prop="onOrderQty" label="在途" width="90" />
        <el-table-column prop="shortageQty" label="缺口" width="90">
          <template #default="{ row }">
            <span :class="Number(row.shortageQty || 0) > 0 ? 'qty-danger' : 'qty-ok'">{{ row.shortageQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="expectedDate" label="预计到货" width="112" />
        <el-table-column prop="substituteMaterial" label="替代料" width="130" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="materialTag(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="suggestion" label="建议" min-width="190" show-overflow-tooltip />
      </el-table>
    </section>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Refresh } from '@element-plus/icons-vue'
import { checkPlanningReadiness, getPlanningOrders } from '@/api/knowflow/erpPlanning.js'

const router = useRouter()
const orderTableRef = ref(null)
const orders = ref([])
const selectedOrders = ref([])
const readinessResult = ref(null)
const loadingOrders = ref(false)
const checking = ref(false)
const apiError = ref('')

const filters = reactive({
  keyword: '',
  readiness: '',
  priority: '',
  dueRange: []
})

const defaultChecks = [
  { name: '商品资料', detail: '等待选择订单后检查商品主数据完整性', status: '待检查', level: 'idle' },
  { name: 'BOM 齐套', detail: '等待展开 BOM 与物料需求', status: '待检查', level: 'idle' },
  { name: '工艺路线', detail: '等待检查工序、工时和工作中心', status: '待检查', level: 'idle' },
  { name: '库存与在途', detail: '等待比对可用量、占用量和在途量', status: '待检查', level: 'idle' }
]

const filteredOrders = computed(() => {
  const [start, end] = filters.dueRange || []
  if (!start || !end) return orders.value
  return orders.value.filter(order => !order.dueDate || (order.dueDate >= start && order.dueDate <= end))
})

const summaryCards = computed(() => {
  const rows = filteredOrders.value
  return [
    { label: '订单数', value: rows.length, hint: '当前筛选结果' },
    { label: '已选订单', value: selectedOrders.value.length, hint: '参与本次检查' },
    { label: '阻断订单', value: rows.filter(row => row.readiness === '阻塞').length, hint: '需要先补齐资料' },
    { label: '物料缺口', value: shortageItems.value.length, hint: '检查结果中的缺口行' }
  ]
})

const readinessLevel = computed(() => {
  if (readinessResult.value?.status === '阻塞') return 'danger'
  if (readinessResult.value?.status === '有风险') return 'warning'
  if (readinessResult.value?.status === '可排产') return 'ok'
  return 'idle'
})

const shortageItems = computed(() =>
  (readinessResult.value?.materialItems || []).filter(item => Number(item.shortageQty || 0) > 0 || String(item.status || '').includes('BOM'))
)

const riskRows = computed(() => {
  const resultRisks = (readinessResult.value?.risks || []).map((risk, index) => ({
    id: `result-${risk.key || index}`,
    key: risk.key,
    title: risk.title,
    level: risk.level,
    text: risk.text,
    suggestion: risk.suggestion
  }))

  const orderIssues = selectedOrders.value.flatMap(order =>
    (order.issues || []).map(issue => ({
      id: `order-${order.id}-${issue.key}`,
      key: issue.key,
      title: `${order.orderNo} · ${issue.title}`,
      level: issue.level,
      text: issue.detail,
      suggestion: issue.actionText,
      route: issue.route,
      query: issue.query
    }))
  )

  return [...resultRisks, ...orderIssues]
})

onMounted(loadOrders)

async function loadOrders() {
  loadingOrders.value = true
  apiError.value = ''
  try {
    orders.value = await getPlanningOrders({
      keyword: filters.keyword || undefined,
      priority: filters.priority || undefined,
      readiness: filters.readiness || undefined
    })
  } catch (error) {
    orders.value = []
    apiError.value = error?.response?.data?.message || error.message || '请确认后端服务和 ERP 规划数据已启动。'
  } finally {
    loadingOrders.value = false
  }
}

async function resetFilters() {
  filters.keyword = ''
  filters.readiness = ''
  filters.priority = ''
  filters.dueRange = []
  await loadOrders()
}

async function selectRiskOrders() {
  selectedOrders.value = []
  await nextTick()
  orderTableRef.value?.clearSelection()
  filteredOrders.value.forEach(order => {
    if (order.readiness === '阻塞' || order.readiness === '有风险' || order.readiness === '待齐套检查') {
      orderTableRef.value?.toggleRowSelection(order, true)
    }
  })
}

async function runReadinessCheck() {
  if (!selectedOrders.value.length) {
    ElMessage.warning('请先选择要检查的订单。')
    return
  }

  const selectedIds = selectedOrders.value.map(order => order.id)
  checking.value = true
  apiError.value = ''
  try {
    readinessResult.value = await checkPlanningReadiness({
      orderIds: selectedIds,
      dateFrom: filters.dueRange?.[0] || undefined,
      dateTo: filters.dueRange?.[1] || undefined,
      goal: 'delivery',
      adjustments: ['lock-rush', 'overtime']
    })
    await loadOrders()
    selectedOrders.value = orders.value.filter(order => selectedIds.includes(order.id))
    await nextTick()
    orderTableRef.value?.clearSelection()
    selectedOrders.value.forEach(order => orderTableRef.value?.toggleRowSelection(order, true))
    ElMessage.success('齐套检查完成，风险和物料缺口已刷新。')
  } catch (error) {
    apiError.value = error?.response?.data?.message || error.message || '齐套检查失败。'
  } finally {
    checking.value = false
  }
}

function openProduct(row) {
  router.push({ path: '/knowflow/erp/products', query: { productCode: row.productCode || '' } })
}

function openIssue(issue) {
  router.push({ path: issue.route || routeForRisk(issue.key), query: issue.query || {} })
}

function openRisk(risk) {
  router.push({ path: risk.route || routeForRisk(risk.key), query: risk.query || queryForRisk(risk.key) })
}

function routeForRisk(key) {
  if (key === 'product') return '/knowflow/erp/products'
  if (key === 'bom' || key === 'routing' || key === 'capacity') return '/knowflow/erp/manufacturing-data'
  if (key === 'material' || key === 'inventory' || key === 'stock') return '/knowflow/erp/warehouse'
  return '/knowflow/erp/planning'
}

function queryForRisk(key) {
  if (key === 'bom') return { tab: 'bom' }
  if (key === 'routing' || key === 'capacity') return { tab: 'routing' }
  if (key === 'material' || key === 'inventory' || key === 'stock') return { focus: 'shortage' }
  return {}
}

function priorityTag(value) {
  if (value === '急单') return 'danger'
  if (value === '高') return 'warning'
  return 'info'
}

function readinessTag(value) {
  if (value === '可排产') return 'success'
  if (value === '有风险' || value === '待齐套检查') return 'warning'
  if (value === '阻塞') return 'danger'
  return 'info'
}

function materialTag(value) {
  if (value === '齐套') return 'success'
  if (value === '低库存') return 'warning'
  if (String(value || '').includes('BOM')) return 'danger'
  return 'info'
}
</script>

<style scoped>
.material-readiness-page {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.filter-panel,
.panel,
.summary-grid article {
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);
}

.page-header {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 24px;
}

.eyebrow {
  display: inline-block;
  margin-bottom: 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 760;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
  letter-spacing: 0;
}

p {
  margin: 7px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.header-actions,
.panel-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-panel {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 150px 130px 260px auto auto;
  gap: 10px;
  padding: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.summary-grid article {
  min-height: 92px;
  padding: 13px;
}

.summary-grid span,
.summary-grid small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.summary-grid strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 24px;
}

.main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 14px;
}

.panel {
  min-width: 0;
  padding: 14px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
}

.panel-title span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.result-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.readiness-score {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.readiness-score.ok {
  background: #ecfdf5;
  border-color: #99f6e4;
}

.readiness-score.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.readiness-score.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.readiness-score span,
.readiness-score small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.readiness-score strong {
  display: block;
  margin: 8px 0;
  color: #0f172a;
  font-size: 24px;
}

.result-counts {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.result-counts article,
.check-list article,
.risk-card,
.ai-explanation {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.result-counts span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.result-counts strong {
  display: block;
  margin-top: 4px;
  color: #0f172a;
  font-size: 20px;
}

.check-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.check-list article {
  display: flex;
  gap: 10px;
  justify-content: space-between;
}

.check-list article.ok {
  background: #ecfdf5;
  border-color: #99f6e4;
}

.check-list article.warn,
.check-list article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.check-list article.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.check-list span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.check-list em {
  flex: 0 0 auto;
  color: #475569;
  font-style: normal;
  font-weight: 700;
}

.ai-explanation p {
  margin-top: 6px;
  font-size: 13px;
}

.risk-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.risk-card {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
}

.risk-card.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.risk-card.warning,
.risk-card.warn {
  background: #fff7ed;
  border-color: #fed7aa;
}

.risk-card.info {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.risk-card p {
  margin-top: 5px;
  font-size: 13px;
}

.risk-card small {
  display: block;
  margin-top: 6px;
  color: #475569;
}

.qty-danger {
  color: #b91c1c;
  font-weight: 800;
}

.qty-ok {
  color: #047857;
  font-weight: 700;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .filter-panel,
  .summary-grid,
  .main-grid,
  .risk-grid {
    grid-template-columns: 1fr;
  }
}
</style>
