<template>
  <section class="delivery-page">
    <KfPageHeader
      eyebrow="ERP Sales"
      title="发货跟踪"
      description="按销售订单跟踪发货单、仓库批次、发货数量、物流信息和客户签收状态。"
    >
      <el-button :icon="DocumentChecked" @click="goSalesOrders">销售订单</el-button>
      <el-button :icon="Refresh" :loading="loading" @click="loadDeliveries">刷新</el-button>
    </KfPageHeader>

    <section class="path-strip">
      <button @click="goRfq">RFQ 询价</button>
      <span>→</span>
      <button @click="goQuotes">报价单</button>
      <span>→</span>
      <button @click="goSalesOrders">销售订单</button>
      <span>→</span>
      <strong>发货跟踪</strong>
    </section>

    <KfListFilterBar @search="loadDeliveries" @reset="resetFilters">
      <el-input
        v-model="filters.keyword"
        class="filter-keyword"
        clearable
        placeholder="搜索发货单、销售订单、客户、仓库或物流单号"
        :prefix-icon="Search"
        @keyup.enter="loadDeliveries"
        @clear="loadDeliveries"
      />
      <el-select v-model="filters.signStatus" clearable placeholder="签收状态" class="filter-select">
        <el-option v-for="item in signStatusOptions" :key="item" :label="item" :value="item" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <KfPaginatedTable
        v-loading="loading"
        :data="deliveries"
        height="560"
        row-key="id"
        empty-text="暂无发货记录"
        @row-click="openDetail"
      >
        <el-table-column prop="deliveryNo" label="发货单号" min-width="160" fixed />
        <el-table-column label="销售订单" min-width="160">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openSalesOrder(row)">{{ row.salesOrderNo }}</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" min-width="170" />
        <el-table-column prop="warehouse" label="仓库" min-width="140" />
        <el-table-column prop="batchNo" label="批次" min-width="160" />
        <el-table-column label="发货数量" width="120" align="right">
          <template #default="{ row }">{{ qty(row.shippedQty, row.unit) }}</template>
        </el-table-column>
        <el-table-column label="物流信息" min-width="190">
          <template #default="{ row }">
            <div class="logistics-cell">
              <strong>{{ row.logisticsCompany }}</strong>
              <span>{{ row.trackingNo }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="签收状态" width="120">
          <template #default="{ row }">
            <el-tag :type="signStatusMeta(row.signStatus)" effect="light">{{ row.signStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="shippedAt" label="发货时间" min-width="150" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="View" @click.stop="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" size="640px" :title="detailTitle" destroy-on-close>
      <template v-if="activeDelivery">
        <section class="detail-section">
          <div class="detail-headline">
            <el-tag :type="signStatusMeta(activeDelivery.signStatus)" effect="light">{{ activeDelivery.signStatus }}</el-tag>
            <el-button link type="primary" @click="openSalesOrder(activeDelivery)">
              销售订单：{{ activeDelivery.salesOrderNo }}
            </el-button>
          </div>
          <dl>
            <div><dt>客户</dt><dd>{{ activeDelivery.customerName }}</dd></div>
            <div><dt>仓库</dt><dd>{{ activeDelivery.warehouse }}</dd></div>
            <div><dt>批次</dt><dd>{{ activeDelivery.batchNo }}</dd></div>
            <div><dt>发货数量</dt><dd>{{ qty(activeDelivery.shippedQty, activeDelivery.unit) }}</dd></div>
            <div><dt>物流公司</dt><dd>{{ activeDelivery.logisticsCompany }}</dd></div>
            <div><dt>物流单号</dt><dd>{{ activeDelivery.trackingNo }}</dd></div>
            <div><dt>发货时间</dt><dd>{{ activeDelivery.shippedAt || '-' }}</dd></div>
            <div><dt>预计到达</dt><dd>{{ activeDelivery.expectedArrival || '-' }}</dd></div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>发货明细</h3>
          <el-table :data="activeDelivery.lines || []" border>
            <el-table-column prop="productCode" label="商品编码" min-width="130" />
            <el-table-column prop="productName" label="商品名称" min-width="180" />
            <el-table-column prop="batchNo" label="批次" min-width="150" />
            <el-table-column label="数量" width="120" align="right">
              <template #default="{ row }">{{ qty(row.quantity, row.unit) }}</template>
            </el-table-column>
          </el-table>
        </section>

        <section class="detail-section">
          <h3>物流时间线</h3>
          <el-timeline>
            <el-timeline-item :timestamp="activeDelivery.shippedAt" type="primary">
              仓库完成出库复核并交接物流
            </el-timeline-item>
            <el-timeline-item :timestamp="activeDelivery.expectedArrival" :type="activeDelivery.signStatus === '已签收' ? 'success' : 'warning'">
              {{ activeDelivery.signStatus === '已签收' ? '客户已签收' : '运输途中，等待客户签收' }}
            </el-timeline-item>
            <el-timeline-item v-if="activeDelivery.signedAt" :timestamp="activeDelivery.signedAt" type="success">
              签收回单已回写销售履约记录
            </el-timeline-item>
          </el-timeline>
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
import { DocumentChecked, Refresh, Search, View } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { fetchDeliveryTrackings } from '@/api/knowflow/erpSalesManagement.js'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const detailVisible = ref(false)
const deliveries = ref([])
const activeDelivery = ref(null)

const filters = reactive({
  keyword: '',
  signStatus: ''
})

const signStatusOptions = ['待发货', '运输中', '已签收', '签收异常']
const detailTitle = computed(() => activeDelivery.value?.deliveryNo || '发货跟踪详情')
const summaryCards = computed(() => {
  const totalQty = deliveries.value.reduce((sum, item) => sum + Number(item.shippedQty || 0), 0)
  return [
    { label: '发货单数', value: deliveries.value.length, hint: '销售订单履约记录' },
    { label: '运输中', value: deliveries.value.filter(item => item.signStatus === '运输中').length, hint: '物流跟踪中' },
    { label: '已签收', value: deliveries.value.filter(item => item.signStatus === '已签收').length, hint: '客户已确认收货' },
    { label: '发货数量', value: totalQty.toLocaleString('zh-CN'), hint: '当前筛选合计' }
  ]
})

onMounted(() => {
  applyRouteQuery()
  loadDeliveries()
})

watch(
  () => route.query,
  () => {
    applyRouteQuery()
    loadDeliveries()
  }
)

async function loadDeliveries() {
  loading.value = true
  try {
    deliveries.value = await fetchDeliveryTrackings(filters)
  } finally {
    loading.value = false
  }
}

function applyRouteQuery() {
  filters.keyword = route.query.salesOrderNo ? String(route.query.salesOrderNo) : filters.keyword
}

function resetFilters() {
  filters.keyword = ''
  filters.signStatus = ''
  loadDeliveries()
}

function openDetail(row) {
  activeDelivery.value = row
  detailVisible.value = true
}

function openSalesOrder(row) {
  router.push({ path: '/knowflow/erp/sales-orders', query: { keyword: row.salesOrderNo } })
}

function goRfq() {
  router.push('/knowflow/erp/rfq-inquiries')
}

function goQuotes() {
  router.push('/knowflow/erp/quotes')
}

function goSalesOrders() {
  router.push('/knowflow/erp/sales-orders')
}

function signStatusMeta(status) {
  const map = {
    待发货: 'warning',
    运输中: 'primary',
    已签收: 'success',
    签收异常: 'danger'
  }
  return map[status] || 'info'
}

function qty(value, unit) {
  return `${Number(value || 0).toLocaleString('zh-CN')} ${unit || ''}`.trim()
}
</script>

<style scoped>
.delivery-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.path-strip,
.summary-grid article,
.filter-bar,
.table-panel,
.detail-section {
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
.logistics-cell span {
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
  max-width: 420px;
}

.filter-select {
  width: 150px;
}

.table-panel {
  overflow: hidden;
}

.logistics-cell strong,
.logistics-cell span {
  display: block;
}

.detail-section {
  margin-bottom: 14px;
  padding: 14px;
}

.detail-headline {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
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

dd {
  margin: 4px 0 0;
  color: #172033;
  font-weight: 700;
}

@media (max-width: 900px) {
  .summary-grid,
  dl {
    grid-template-columns: 1fr;
  }

  .filter-bar {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-keyword,
  .filter-select {
    width: 100%;
    max-width: none;
  }
}
</style>
