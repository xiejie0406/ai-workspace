<template>
  <section class="sales-orders-page">
    <KfPageHeader
      eyebrow="ERP Sales"
      title="销售订单"
      description="承接客户已接受报价，统一跟踪排产、发货、开票和收款状态。"
    >
      <el-button :icon="Money" @click="goQuotes">查看报价</el-button>
      <el-button :icon="Refresh" :loading="loading" @click="loadOrders">刷新</el-button>
    </KfPageHeader>

    <section class="path-strip">
      <button @click="goRfq">RFQ 询价</button>
      <span>→</span>
      <button @click="goQuotes">报价单</button>
      <span>→</span>
      <strong>销售订单</strong>
      <span>→</span>
      <button @click="goDeliveries">发货跟踪</button>
    </section>

    <KfListFilterBar @search="loadOrders" @reset="resetFilters">
      <el-input
        v-model="filters.keyword"
        class="filter-keyword"
        clearable
        placeholder="搜索销售订单、客户或来源报价"
        :prefix-icon="Search"
        @keyup.enter="loadOrders"
        @clear="loadOrders"
      />
      <el-select v-model="filters.status" clearable placeholder="订单状态" class="filter-select">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-input v-model="filters.quoteId" clearable placeholder="来源报价 ID" class="filter-id" />
    </KfListFilterBar>

    <section class="table-panel">
      <KfPaginatedTable
        v-loading="loading"
        :data="orders"
        height="560"
        row-key="id"
        empty-text="暂无销售订单"
        @row-click="openDetail"
      >
        <el-table-column prop="salesOrderNo" label="销售订单" min-width="160" fixed />
        <el-table-column label="来源报价" width="120">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openSourceQuote(row)">{{ row.quoteNo || `QT#${row.quoteId}` }}</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" min-width="170" />
        <el-table-column prop="orderDate" label="订单日期" width="120" />
        <el-table-column prop="dueDate" label="交期" width="120" />
        <el-table-column prop="itemSummary" label="商品明细" min-width="180" />
        <el-table-column label="排产" width="118">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.productionStatus)" effect="light">{{ row.productionStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发货" width="118">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.deliveryStatus)" effect="light">{{ row.deliveryStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开票" width="118">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.invoiceStatus)" effect="light">{{ row.invoiceStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收款" width="118">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.paymentStatus)" effect="light">{{ row.paymentStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="金额" width="130" align="right">
          <template #default="{ row }">{{ money(row.totalAmount, row.currency) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="View" @click.stop="openDetail(row)">详情</el-button>
            <el-button size="small" type="primary" @click.stop="openDeliveries(row)">发货</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" size="72%" :title="detailTitle" destroy-on-close>
      <template v-if="activeOrder">
        <section class="detail-head">
          <div>
            <el-tag :type="orderStatusMeta(activeOrder.orderStatus).type" effect="light">
              {{ orderStatusMeta(activeOrder.orderStatus).label }}
            </el-tag>
            <el-button link type="primary" @click="openSourceQuote(activeOrder)">
              来源报价：{{ activeOrder.quoteNo || `QT#${activeOrder.quoteId}` }}
            </el-button>
            <span>客户：{{ activeOrder.customerName || '-' }}</span>
          </div>
          <div class="detail-actions">
            <el-button
              v-if="activeOrder.orderStatus === 'draft'"
              type="primary"
              :icon="Check"
              :loading="actionLoading"
              @click="confirmOrder(activeOrder)"
            >
              确认订单
            </el-button>
            <el-button
              v-if="activeOrder.orderStatus === 'confirmed'"
              type="primary"
              :icon="Upload"
              :loading="actionLoading"
              @click="pushToPlanning(activeOrder)"
            >
              推入订单池
            </el-button>
            <el-button
              v-if="['draft', 'confirmed'].includes(activeOrder.orderStatus)"
              :icon="Close"
              :loading="actionLoading"
              @click="cancelOrder(activeOrder)"
            >
              取消订单
            </el-button>
          </div>
        </section>

        <section class="detail-grid">
          <article class="info-panel">
            <h3>订单主信息</h3>
            <dl>
              <div><dt>订单日期</dt><dd>{{ activeOrder.orderDate }}</dd></div>
              <div><dt>交期</dt><dd>{{ activeOrder.dueDate }}</dd></div>
              <div><dt>币种</dt><dd>{{ activeOrder.currency || 'CNY' }}</dd></div>
              <div><dt>金额</dt><dd>{{ money(activeOrder.totalAmount, activeOrder.currency) }}</dd></div>
              <div><dt>付款条件</dt><dd>{{ activeOrder.paymentTerms || '-' }}</dd></div>
              <div><dt>交付条款</dt><dd>{{ activeOrder.deliveryTerms || '-' }}</dd></div>
            </dl>
          </article>
          <article class="info-panel">
            <h3>履约状态</h3>
            <div class="status-grid">
              <div><span>排产状态</span><strong>{{ activeOrder.productionStatus }}</strong></div>
              <div><span>发货状态</span><strong>{{ activeOrder.deliveryStatus }}</strong></div>
              <div><span>开票状态</span><strong>{{ activeOrder.invoiceStatus }}</strong></div>
              <div><span>收款状态</span><strong>{{ activeOrder.paymentStatus }}</strong></div>
            </div>
          </article>
        </section>

        <section class="lines-panel">
          <div class="section-head">
            <h3>商品明细</h3>
            <el-button link type="primary" @click="openDeliveries(activeOrder)">查看发货跟踪</el-button>
          </div>
          <el-table :data="activeOrder.lines || []" border>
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
              <template #default="{ row }">{{ row.requiredDeliveryDate || activeOrder.dueDate || '-' }}</template>
            </el-table-column>
          </el-table>
        </section>

        <section class="detail-grid bottom-grid">
          <article class="info-panel">
            <h3>排产关联</h3>
            <div v-if="activeOrder.planningOrders?.length" class="linked-list">
              <div v-for="order in activeOrder.planningOrders" :key="order.id">
                <strong>{{ order.orderNo }}</strong>
                <span>{{ order.productCode }} / {{ order.qty }}</span>
              </div>
            </div>
            <el-empty v-else description="订单尚未进入订单池" :image-size="72" />
          </article>
          <article class="info-panel">
            <h3>审计记录</h3>
            <el-timeline>
              <el-timeline-item v-for="log in activeOrder.auditLogs || []" :key="log.id" :timestamp="formatTime(log.createdAt)">
                <strong>{{ actionLabel(log.action) }}</strong>
                <span>{{ log.operatorName || 'system' }}</span>
              </el-timeline-item>
            </el-timeline>
          </article>
        </section>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Close, Money, Refresh, Search, Upload, View } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import {
  cancelSalesOrder,
  confirmSalesOrder,
  fetchSalesOrderDetail,
  fetchSalesOrders,
  pushSalesOrderToPlanning
} from '@/api/knowflow/erpSalesManagement.js'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const actionLoading = ref(false)
const detailVisible = ref(false)
const orders = ref([])
const activeOrder = ref(null)
const openedQueryQuoteId = ref('')

const filters = reactive({
  keyword: '',
  status: '',
  quoteId: ''
})

const statusOptions = [
  { label: '待确认', value: 'draft', type: 'warning' },
  { label: '已确认', value: 'confirmed', type: 'primary' },
  { label: '已入订单池', value: 'pushed_to_pool', type: 'success' },
  { label: '已取消', value: 'cancelled', type: 'info' }
]

const detailTitle = computed(() => activeOrder.value?.salesOrderNo || '销售订单详情')
const summaryCards = computed(() => {
  const shipped = orders.value.filter(item => ['部分发货', '已发货', '已签收'].includes(item.deliveryStatus)).length
  const invoiced = orders.value.filter(item => ['部分开票', '已开票'].includes(item.invoiceStatus)).length
  return [
    { label: '订单总数', value: orders.value.length, hint: '来源报价转化' },
    { label: '待排产', value: orders.value.filter(item => item.productionStatus === '待排产').length, hint: '需进入订单池' },
    { label: '已发货', value: shipped, hint: '含部分发货' },
    { label: '已开票', value: invoiced, hint: '应收链路' }
  ]
})

onMounted(() => {
  applyRouteQuery()
  loadOrders()
})

watch(
  () => route.query,
  () => {
    applyRouteQuery()
    loadOrders()
  }
)

async function loadOrders() {
  loading.value = true
  try {
    orders.value = await fetchSalesOrders(filters)
    if (filters.quoteId && openedQueryQuoteId.value !== filters.quoteId) {
      openedQueryQuoteId.value = filters.quoteId
      const row = orders.value.find(item => String(item.quoteId || '') === String(filters.quoteId))
      if (row) await openDetail(row)
    }
  } finally {
    loading.value = false
  }
}

function applyRouteQuery() {
  filters.quoteId = route.query.quoteId ? String(route.query.quoteId) : filters.quoteId
  filters.keyword = route.query.keyword ? String(route.query.keyword) : filters.keyword
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  filters.quoteId = ''
  loadOrders()
}

async function openDetail(row) {
  detailVisible.value = true
  activeOrder.value = await fetchSalesOrderDetail(row.id)
}

async function confirmOrder(order) {
  await runAction(async () => {
    activeOrder.value = await confirmSalesOrder(order.id)
    ElMessage.success('销售订单已确认')
  })
}

async function pushToPlanning(order) {
  await ElMessageBox.confirm('确认后会按销售订单明细生成订单池记录，供排产和齐套检查继续处理。', '推入订单池', {
    type: 'warning',
    confirmButtonText: '推入',
    cancelButtonText: '取消'
  })
  await runAction(async () => {
    const result = await pushSalesOrderToPlanning(order.id)
    activeOrder.value = result.order
    ElMessage.success(result.message || `已生成 ${result.createdCount || 0} 条订单池记录`)
  })
}

async function cancelOrder(order) {
  await ElMessageBox.confirm('确认取消该销售订单？已进入订单池的订单需要在履约链路中处理。', '取消销售订单', {
    type: 'warning',
    confirmButtonText: '确认取消',
    cancelButtonText: '返回'
  })
  await runAction(async () => {
    activeOrder.value = await cancelSalesOrder(order.id)
    ElMessage.success('销售订单已取消')
  })
}

async function runAction(callback) {
  actionLoading.value = true
  try {
    await callback()
    await loadOrders()
  } finally {
    actionLoading.value = false
  }
}

function openSourceQuote(order) {
  if (!order.quoteId) return
  router.push({ path: '/knowflow/erp/quotes', query: { quoteId: order.quoteId } })
}

function openDeliveries(order) {
  router.push({ path: '/knowflow/erp/delivery-tracking', query: { salesOrderNo: order.salesOrderNo } })
}

function goRfq() {
  router.push('/knowflow/erp/rfq-inquiries')
}

function goQuotes() {
  router.push('/knowflow/erp/quotes')
}

function goDeliveries() {
  router.push('/knowflow/erp/delivery-tracking')
}

function orderStatusMeta(status) {
  return statusOptions.find(item => item.value === status) || { label: status || '-', type: 'info' }
}

function statusColor(status) {
  if (['已入订单池', '已发货', '已签收', '已开票', '已收款'].includes(status)) return 'success'
  if (['待排产', '待发货', '未开票', '未收款', '待确认'].includes(status)) return 'warning'
  if (['已取消', '已作废'].includes(status)) return 'info'
  return 'primary'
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
    create_sales_order_draft: '生成销售订单',
    confirm_sales_order_draft: '确认销售订单',
    push_sales_order_draft_to_order_pool: '推入订单池',
    cancel_sales_order_draft: '取消销售订单'
  }
  return map[action] || action || '-'
}
</script>

<style scoped>
.sales-orders-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.path-strip,
.summary-grid article,
.filter-bar,
.table-panel,
.info-panel,
.lines-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.path-strip {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 10px 12px;
  color: #64748b;
}

.path-strip button {
  color: #0f766e;
  font-weight: 800;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.path-strip strong {
  color: #172033;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.summary-grid article {
  padding: 14px;
}

.summary-grid span,
.summary-grid em,
dt,
.status-grid span,
.linked-list span,
.detail-head span {
  color: #64748b;
  font-size: 12px;
  font-style: normal;
}

.summary-grid strong {
  display: block;
  margin: 6px 0;
  color: #172033;
  font-size: 22px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 12px;
}

.filter-keyword {
  max-width: 340px;
}

.filter-select,
.filter-id {
  width: 160px;
}

.table-panel {
  overflow: hidden;
}

.detail-head {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 14px;
  border-bottom: 1px solid #e5e7eb;
}

.detail-head > div {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.detail-actions {
  justify-content: flex-end;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  gap: 14px;
  margin-top: 14px;
}

.bottom-grid {
  align-items: start;
}

.info-panel,
.lines-panel {
  padding: 14px;
}

h3 {
  margin: 0 0 12px;
  color: #172033;
  font-size: 15px;
}

dl,
.status-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
}

dd {
  margin: 4px 0 0;
  color: #172033;
  font-weight: 700;
}

.status-grid div,
.linked-list div {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.status-grid strong {
  display: block;
  margin-top: 5px;
}

.lines-panel {
  margin-top: 14px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.linked-list {
  display: grid;
  gap: 8px;
}

.linked-list div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
}

@media (max-width: 900px) {
  .summary-grid,
  .detail-grid,
  dl,
  .status-grid {
    grid-template-columns: 1fr;
  }

  .filter-bar,
  .detail-head {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-keyword,
  .filter-select,
  .filter-id {
    width: 100%;
    max-width: none;
  }
}
</style>
