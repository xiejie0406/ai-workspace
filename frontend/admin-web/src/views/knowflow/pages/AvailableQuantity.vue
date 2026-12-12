<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>可用量查询</h1>
        <p>按商品、仓库和库位解释库存可承诺数量，区分现有量、预留量、冻结量、待入库、待出库和最终可用量。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button class="done" @click="router.push('/knowflow/erp/warehouse')">库存台账</button>
      <button class="active">可用量</button>
      <button @click="router.push('/knowflow/erp/inbound-orders')">入库单</button>
      <button @click="router.push('/knowflow/erp/outbound-orders')">出库单</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">流水追溯</button>
    </section>

    <section class="filter-panel">
      <el-input v-model="query.keyword" placeholder="商品编码 / 名称 / 批次" clearable @keyup.enter="handleSearch" @clear="handleSearch" />
      <el-select v-model="query.warehouseCode" placeholder="仓库" clearable @change="handleSearch">
        <el-option v-for="warehouse in warehouses" :key="warehouse.warehouseCode" :label="warehouse.warehouseName" :value="warehouse.warehouseCode" />
      </el-select>
      <el-input v-model="query.locationCode" placeholder="库位" clearable @keyup.enter="handleSearch" @clear="handleSearch" />
      <el-input-number v-model="query.requiredQty" :min="0" :precision="2" :step="10" placeholder="需求数量" />
      <el-button type="primary" :icon="Search" :loading="loading" @click="handleSearch">查询</el-button>
    </section>

    <section class="summary-grid">
      <article>
        <span>现有量</span>
        <strong>{{ formatQty(onHandQty) }}</strong>
        <small>账面库存余额，尚未扣除预留、冻结和待出影响。</small>
      </article>
      <article>
        <span>预留量</span>
        <strong>{{ formatQty(reservedQty) }}</strong>
        <small>已被销售出库、生产领料或仓库任务占用的数量。</small>
      </article>
      <article>
        <span>冻结量</span>
        <strong>{{ formatQty(frozenQty) }}</strong>
        <small>质检、异常、盘点差异或主管冻结后不可承诺的数量。</small>
      </article>
      <article>
        <span>待入库</span>
        <strong>{{ formatQty(pendingInboundQty) }}</strong>
        <small>已创建或已收货但尚未完成上架的入库单数量。</small>
      </article>
      <article>
        <span>待出库</span>
        <strong>{{ formatQty(pendingOutboundQty) }}</strong>
        <small>已创建、已分配或待发货的出库单需求数量。</small>
      </article>
      <article :class="availabilityResult">
        <span>可用量</span>
        <strong>{{ formatQty(availableQty) }}</strong>
        <small>现有量 - 预留量 - 冻结量；用于订单池、齐套检查和出库分配。</small>
      </article>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>可用量明细</strong>
        <span>同一商品可按仓库、库位和批次继续追踪到库存流水。</span>
      </div>
      <el-table :data="records" v-loading="loading" height="390" size="small" border>
        <el-table-column prop="itemCode" label="商品编码" width="125" fixed />
        <el-table-column prop="itemName" label="商品名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="135" />
        <el-table-column prop="locationCode" label="库位" width="110" />
        <el-table-column prop="lotNo" label="批次" min-width="130" />
        <el-table-column prop="onHandQty" label="现有量" width="95" />
        <el-table-column prop="reservedQty" label="预留量" width="95" />
        <el-table-column prop="frozenQty" label="冻结量" width="95" />
        <el-table-column prop="availableQty" label="可用量" width="95" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sourceDocument" label="来源单据" min-width="150" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openLedger(row)">台账</el-button>
            <el-button link type="primary" @click="openTransactions(row)">流水</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="two-column">
      <div class="table-panel">
        <div class="panel-title">
          <strong>待入库影响</strong>
          <span>这些单据不会直接增加可用量，需完成收货、质检和上架后才进入台账。</span>
        </div>
        <el-table :data="pendingInboundRows" height="240" size="small" border>
          <el-table-column prop="inboundNo" label="入库单" min-width="150" />
          <el-table-column prop="warehouseName" label="仓库" min-width="120" />
          <el-table-column prop="status" label="状态" width="110">
            <template #default="{ row }">{{ statusText(row.status) }}</template>
          </el-table-column>
          <el-table-column prop="totalQty" label="计划数" width="90" />
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="router.push(`/knowflow/erp/inbound-orders?source=${row.inboundNo}`)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="table-panel">
        <div class="panel-title">
          <strong>待出库影响</strong>
          <span>出库单会通过预留和发货扣减库存，避免在台账上裸改数量。</span>
        </div>
        <el-table :data="pendingOutboundRows" height="240" size="small" border>
          <el-table-column prop="outboundNo" label="出库单" min-width="150" />
          <el-table-column prop="customerName" label="客户" min-width="130" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="110">
            <template #default="{ row }">{{ statusText(row.status) }}</template>
          </el-table-column>
          <el-table-column prop="totalQty" label="需求数" width="90" />
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="router.push(`/knowflow/erp/outbound-orders?source=${row.outboundNo}`)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files, Refresh, Search, Van } from '@element-plus/icons-vue'
import {
  getAvailableQuantity,
  getInboundOrders,
  getOutboundOrders,
  getWarehouseDashboard
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const loading = ref(false)
const warehouses = ref([])
const payload = reactive({
  records: [],
  availableQty: 0,
  shortageQty: 0,
  result: 'available'
})
const inboundOrders = ref([])
const outboundOrders = ref([])
const query = reactive({
  keyword: '',
  warehouseCode: '',
  locationCode: '',
  requiredQty: 100
})

const records = computed(() => payload.records || [])
const onHandQty = computed(() => sum(records.value, 'onHandQty'))
const reservedQty = computed(() => sum(records.value, 'reservedQty'))
const frozenQty = computed(() => sum(records.value, 'frozenQty'))
const availableQty = computed(() => Number(payload.availableQty ?? sum(records.value, 'availableQty')))
const pendingInboundRows = computed(() => inboundOrders.value.filter(row => !['completed', 'cancelled'].includes(row.status)))
const pendingOutboundRows = computed(() => outboundOrders.value.filter(row => !['shipped', 'cancelled'].includes(row.status)))
const pendingInboundQty = computed(() => sum(pendingInboundRows.value, 'totalQty') - sum(pendingInboundRows.value, 'receivedQty'))
const pendingOutboundQty = computed(() => sum(pendingOutboundRows.value, 'totalQty') - sum(pendingOutboundRows.value, 'shippedQty'))
const availabilityResult = computed(() => Number(payload.shortageQty || 0) > 0 ? 'danger' : 'success')

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, itemCode: query.keyword }
    const [dashboard, available, inbound, outbound] = await Promise.all([
      getWarehouseDashboard(),
      getAvailableQuantity(params),
      getInboundOrders({ warehouseCode: query.warehouseCode }),
      getOutboundOrders({ warehouseCode: query.warehouseCode })
    ])
    warehouses.value = dashboard.warehouses || []
    Object.assign(payload, available)
    inboundOrders.value = inbound || []
    outboundOrders.value = outbound || []
  } catch (error) {
    ElMessage.error('可用量查询失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

function openLedger(row) {
  router.push(`/knowflow/erp/warehouse?itemCode=${encodeURIComponent(row.itemCode || '')}`)
}

function openTransactions(row) {
  router.push(`/knowflow/erp/inventory-transactions?sourceBizNo=${encodeURIComponent(row.sourceDocument || row.itemCode || '')}`)
}

function sum(rows, key) {
  return rows.reduce((total, row) => total + Number(row?.[key] || 0), 0)
}

function formatQty(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function statusType(status) {
  return {
    available: 'success',
    reserved: 'warning',
    shortage: 'danger',
    inspection: 'warning',
    frozen: 'danger'
  }[status] || 'info'
}

function statusText(status) {
  return {
    available: '可用',
    reserved: '已预留',
    shortage: '短缺',
    inspection: '待检',
    frozen: '冻结',
    created: '已创建',
    received: '已收货',
    quality_passed: '质检通过',
    quality_hold: '质检待处理',
    completed: '已完成',
    allocated: '已分配',
    partial_allocated: '部分分配',
    shipped: '已发货',
    cancelled: '已取消'
  }[status] || status || '-'
}
</script>

<style scoped>
.warehouse-subpage {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.filter-panel,
.table-panel,
.summary-grid article,
.flow-strip {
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
}

p {
  margin: 7px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.flow-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 10px;
}

.flow-strip button {
  min-height: 34px;
  padding: 0 12px;
  color: #475569;
  font-weight: 700;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.flow-strip button.active,
.flow-strip button.done {
  color: #0f766e;
  background: #ecfeff;
  border-color: #99f6e4;
}

.filter-panel {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 160px 140px 150px auto;
  gap: 10px;
  padding: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 10px;
}

.summary-grid article {
  min-height: 112px;
  padding: 13px;
}

.summary-grid span,
.summary-grid small {
  display: block;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.summary-grid strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 24px;
}

.summary-grid article.success strong {
  color: #047857;
}

.summary-grid article.danger strong {
  color: #b91c1c;
}

.table-panel {
  min-width: 0;
  padding: 12px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
}

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

.two-column {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .filter-panel,
  .summary-grid,
  .two-column {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
