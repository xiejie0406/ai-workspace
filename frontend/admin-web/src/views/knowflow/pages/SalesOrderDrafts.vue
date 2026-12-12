<template>
  <div class="sales-order-drafts-page">
    <KfPageHeader title="销售订单草稿" description="承接已接受报价，核对后推入订单池进入排产齐套检查。">
      <el-button :icon="Refresh" :loading="loading" @click="loadDrafts">刷新</el-button>
    </KfPageHeader>

    <section class="filter-bar">
      <el-input
        v-model="filters.keyword"
        class="filter-keyword"
        clearable
        placeholder="搜索草稿号、客户或报价 ID"
        :prefix-icon="Search"
        @keyup.enter="loadDrafts"
      />
      <el-select v-model="filters.status" clearable placeholder="状态" class="filter-select">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-input v-model="filters.quoteId" clearable placeholder="来源报价 ID" class="filter-id" />
      <el-button type="primary" :icon="Search" @click="loadDrafts">查询</el-button>
    </section>

    <section class="draft-table-panel">
      <el-table v-loading="loading" :data="drafts" height="560" @row-click="openDetail">
        <el-table-column prop="salesOrderNo" label="草稿号" min-width="150" fixed />
        <el-table-column prop="quoteId" label="来源报价" width="110">
          <template #default="{ row }">QT#{{ row.quoteId }}</template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" min-width="170" />
        <el-table-column prop="totalAmount" label="金额" width="130" align="right">
          <template #default="{ row }">{{ money(row.totalAmount, row.currency) }}</template>
        </el-table-column>
        <el-table-column prop="orderStatus" label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="statusMeta(row.orderStatus).type" effect="light">
              {{ statusMeta(row.orderStatus).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="View" @click.stop="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.orderStatus === 'confirmed'"
              size="small"
              type="primary"
              :icon="Upload"
              @click.stop="pushDraft(row)"
            >
              推入订单池
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-drawer v-model="detailVisible" size="62%" :title="detailTitle" destroy-on-close>
      <template v-if="selectedDraft">
        <div class="detail-actions">
          <el-tag :type="statusMeta(selectedDraft.order.orderStatus).type" effect="light">
            {{ statusMeta(selectedDraft.order.orderStatus).label }}
          </el-tag>
          <el-button link type="primary" @click="openSourceQuote(selectedDraft.order)">来源报价：QT#{{ selectedDraft.order.quoteId }}</el-button>
          <span>客户：{{ selectedDraft.order.customerName || '-' }}</span>
          <div class="detail-action-buttons">
            <el-button
              v-if="selectedDraft.order.orderStatus === 'draft'"
              type="primary"
              :icon="Check"
              :loading="actionLoading"
              @click="confirmDraft(selectedDraft.order)"
            >
              确认草稿
            </el-button>
            <el-button
              v-if="selectedDraft.order.orderStatus === 'confirmed'"
              type="primary"
              :icon="Upload"
              :loading="actionLoading"
              @click="pushDraft(selectedDraft.order)"
            >
              推入订单池
            </el-button>
            <el-button
              v-if="['draft', 'confirmed'].includes(selectedDraft.order.orderStatus)"
              :icon="Close"
              :loading="actionLoading"
              @click="cancelDraft(selectedDraft.order)"
            >
              取消草稿
            </el-button>
            <el-button
              v-if="selectedDraft.order.orderStatus === 'pushed_to_pool'"
              type="success"
              plain
              @click="openOrderPool(selectedDraft.order)"
            >
              查看订单池
            </el-button>
          </div>
        </div>

        <section class="detail-grid">
          <div class="info-panel">
            <h3>主信息</h3>
            <dl>
              <div><dt>草稿号</dt><dd>{{ selectedDraft.order.salesOrderNo }}</dd></div>
              <div><dt>币种</dt><dd>{{ selectedDraft.order.currency || 'CNY' }}</dd></div>
              <div><dt>金额</dt><dd>{{ money(selectedDraft.order.totalAmount, selectedDraft.order.currency) }}</dd></div>
              <div><dt>付款条款</dt><dd>{{ selectedDraft.order.paymentTerms || '-' }}</dd></div>
              <div><dt>交付条款</dt><dd>{{ selectedDraft.order.deliveryTerms || '-' }}</dd></div>
              <div><dt>备注</dt><dd>{{ selectedDraft.order.remark || '-' }}</dd></div>
            </dl>
          </div>
          <div class="info-panel">
            <h3>订单池结果</h3>
            <div v-if="selectedDraft.planningOrders?.length" class="planning-list">
              <div v-for="order in selectedDraft.planningOrders" :key="order.id">
                <strong>{{ order.orderNo }}</strong>
                <span>{{ order.productCode }} / {{ order.qty }}</span>
              </div>
            </div>
            <el-empty v-else description="尚未推入订单池" :image-size="72" />
          </div>
        </section>

        <section class="lines-panel">
          <h3>草稿明细</h3>
          <el-table :data="selectedDraft.lines || []" border>
            <el-table-column prop="lineNo" label="#" width="64" />
            <el-table-column prop="productCode" label="商品编码" min-width="130" />
            <el-table-column prop="productName" label="商品名称" min-width="180" />
            <el-table-column prop="customerPartNo" label="客户料号" min-width="130" />
            <el-table-column prop="quantity" label="数量" width="110" align="right">
              <template #default="{ row }">{{ qty(row) }}</template>
            </el-table-column>
            <el-table-column prop="unitPrice" label="单价" width="110" align="right">
              <template #default="{ row }">{{ number(row.unitPrice) }}</template>
            </el-table-column>
            <el-table-column prop="lineAmount" label="金额" width="130" align="right">
              <template #default="{ row }">{{ number(row.lineAmount) }}</template>
            </el-table-column>
            <el-table-column prop="requiredDeliveryDate" label="交期" width="130">
              <template #default="{ row }">{{ row.requiredDeliveryDate || '-' }}</template>
            </el-table-column>
          </el-table>
        </section>

        <section class="audit-panel">
          <h3>审计记录</h3>
          <el-timeline>
            <el-timeline-item v-for="log in selectedDraft.auditLogs || []" :key="log.id" :timestamp="formatTime(log.createdAt)">
              <strong>{{ actionLabel(log.action) }}</strong>
              <span>{{ log.operatorName || 'system' }}</span>
            </el-timeline-item>
          </el-timeline>
        </section>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Close, Refresh, Search, Upload, View } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import {
  cancelSalesOrderDraft,
  confirmSalesOrderDraft,
  getSalesOrderDraft,
  getSalesOrderDrafts,
  pushSalesOrderDraftToOrderPool
} from '@/api/knowflow/erpSalesOrderDraft.js'

const router = useRouter()
const loading = ref(false)
const actionLoading = ref(false)
const detailVisible = ref(false)
const drafts = ref([])
const selectedDraft = ref(null)
const filters = reactive({
  keyword: '',
  status: '',
  quoteId: ''
})

const statusOptions = [
  { label: '待确认', value: 'draft', type: 'warning' },
  { label: '已确认', value: 'confirmed', type: 'primary' },
  { label: '已推入订单池', value: 'pushed_to_pool', type: 'success' },
  { label: '已取消', value: 'cancelled', type: 'info' }
]

const detailTitle = computed(() => selectedDraft.value?.order?.salesOrderNo || '销售订单草稿详情')
const summaryCards = computed(() => {
  const countByStatus = status => drafts.value.filter(item => item.orderStatus === status).length
  return [
    { label: '草稿总数', value: drafts.value.length },
    { label: '待确认', value: countByStatus('draft') },
    { label: '待推入订单池', value: countByStatus('confirmed') },
    { label: '已入池', value: countByStatus('pushed_to_pool') }
  ]
})

onMounted(loadDrafts)

async function loadDrafts() {
  loading.value = true
  try {
    const params = {
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      quoteId: filters.quoteId || undefined
    }
    drafts.value = await getSalesOrderDrafts(params)
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detailVisible.value = true
  selectedDraft.value = await getSalesOrderDraft(row.id)
}

async function confirmDraft(order) {
  await runAction(async () => {
    selectedDraft.value = await confirmSalesOrderDraft(order.id, { operatorName: 'sales' })
    ElMessage.success('销售订单草稿已确认')
  })
}

async function pushDraft(order) {
  await ElMessageBox.confirm('推入后会按草稿明细生成待排产订单，后续在订单池处理齐套检查。', '推入订单池', {
    type: 'warning',
    confirmButtonText: '推入',
    cancelButtonText: '取消'
  })
  await runAction(async () => {
    const result = await pushSalesOrderDraftToOrderPool(order.id, { operatorName: 'sales' })
    selectedDraft.value = result.draft
    ElMessage.success(result.message || `已生成 ${result.createdCount || 0} 条订单池记录`)
  })
}

async function cancelDraft(order) {
  await ElMessageBox.confirm('确认取消该销售订单草稿？已推入订单池的草稿不能在此取消。', '取消草稿', {
    type: 'warning',
    confirmButtonText: '确认取消',
    cancelButtonText: '返回'
  })
  await runAction(async () => {
    selectedDraft.value = await cancelSalesOrderDraft(order.id, { operatorName: 'sales' })
    ElMessage.success('销售订单草稿已取消')
  })
}

function openSourceQuote(order) {
  router.push({ path: '/knowflow/erp/quotes', query: { quoteId: order.quoteId } })
}

function openOrderPool(order) {
  router.push({ path: '/knowflow/erp/planning', query: { sourceType: 'sales_order_draft', sourceId: order.id } })
}

async function runAction(callback) {
  actionLoading.value = true
  try {
    await callback()
    await loadDrafts()
  } finally {
    actionLoading.value = false
  }
}

function statusMeta(status) {
  return statusOptions.find(item => item.value === status) || { label: status || '-', type: 'info' }
}

function money(value, currency = 'CNY') {
  return `${currency || 'CNY'} ${number(value)}`
}

function number(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function qty(row) {
  return `${Number(row.quantity || 0).toLocaleString('zh-CN')} ${row.unit || ''}`.trim()
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '-'
}

function actionLabel(action) {
  const map = {
    accept_quote: '客户接受报价',
    create_sales_order_draft: '生成销售订单草稿',
    confirm_sales_order_draft: '确认销售订单草稿',
    push_sales_order_draft_to_order_pool: '推入订单池',
    cancel_sales_order_draft: '取消销售订单草稿'
  }
  return map[action] || action || '-'
}
</script>

<style scoped>
.sales-order-drafts-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-bar,
.draft-table-panel,
.info-panel,
.lines-panel,
.audit-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 12px;
}

.filter-keyword {
  max-width: 320px;
}

.filter-select {
  width: 160px;
}

.filter-id {
  width: 160px;
}

.draft-table-panel {
  overflow: hidden;
}

.detail-actions {
  display: flex;
  gap: 12px;
  align-items: center;
  padding-bottom: 14px;
  color: #475569;
  border-bottom: 1px solid #e5e7eb;
}

.detail-action-buttons {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 0.8fr);
  gap: 14px;
  margin-top: 14px;
}

.info-panel,
.lines-panel,
.audit-panel {
  padding: 14px;
}

h3 {
  margin: 0 0 12px;
  color: #172033;
  font-size: 15px;
}

dl {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
}

dt {
  color: #64748b;
  font-size: 12px;
}

dd {
  margin: 4px 0 0;
  color: #172033;
  font-weight: 700;
}

.planning-list {
  display: grid;
  gap: 8px;
}

.planning-list div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.planning-list span {
  color: #64748b;
}

.lines-panel,
.audit-panel {
  margin-top: 14px;
}

.audit-panel :deep(.el-timeline) {
  padding-left: 4px;
}

.audit-panel span {
  margin-left: 8px;
  color: #64748b;
}

@media (max-width: 900px) {
  .filter-bar,
  .detail-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-keyword,
  .filter-select,
  .filter-id {
    width: 100%;
    max-width: none;
  }

  .detail-grid,
  dl {
    grid-template-columns: 1fr;
  }

  .detail-action-buttons {
    margin-left: 0;
  }
}
</style>
