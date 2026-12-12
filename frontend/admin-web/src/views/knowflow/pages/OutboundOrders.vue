<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>出库单</h1>
        <p>从销售发货、生产领料或调拨转出生成出库需求，经过可用量检查、库存分配、拣货和发货扣减台账。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadOrders">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="createSample">新建出库单</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button @click="router.push('/knowflow/erp/available-quantity')">可用量检查</button>
      <button class="active">出库单</button>
      <button>库存分配</button>
      <button>拣货发货</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">扣减流水</button>
    </section>

    <section class="filter-panel">
      <el-input v-model="query.keyword" placeholder="出库单 / 客户 / 来源单" clearable @keyup.enter="handleSearch" @clear="handleSearch" />
      <el-select v-model="query.warehouseCode" placeholder="仓库" clearable @change="handleSearch">
        <el-option v-for="warehouse in warehouses" :key="warehouse.warehouseCode" :label="warehouse.warehouseName" :value="warehouse.warehouseCode" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable @change="handleSearch">
        <el-option label="已创建" value="created" />
        <el-option label="部分分配" value="partial_allocated" />
        <el-option label="已分配" value="allocated" />
        <el-option label="已发货" value="shipped" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
    </section>

    <section class="summary-grid">
      <article>
        <span>待检查</span>
        <strong>{{ countByStatus('created') }}</strong>
        <small>新出库需求需先做可用量检查，避免占用冻结或待检库存。</small>
      </article>
      <article>
        <span>已分配</span>
        <strong>{{ allocatedCount }}</strong>
        <small>已形成预留，后续按批次和库位生成拣货建议。</small>
      </article>
      <article>
        <span>需求数量</span>
        <strong>{{ formatQty(totalDemandQty) }}</strong>
        <small>当前列表出库需求总量。</small>
      </article>
      <article>
        <span>已发数量</span>
        <strong>{{ formatQty(totalShippedQty) }}</strong>
        <small>发货确认后库存台账扣减并写入流水。</small>
      </article>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>出库单列表</strong>
        <span>出库单会驱动预留、拣货和发货流水；库存台账不直接手工扣减。</span>
      </div>
      <el-table :data="orders" v-loading="loading" height="520" size="small" border>
        <el-table-column prop="outboundNo" label="出库单号" min-width="165" fixed />
        <el-table-column prop="sourceOrderNo" label="来源单据" min-width="145" />
        <el-table-column prop="customerName" label="客户 / 去向" min-width="150" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="出库仓库" min-width="135" />
        <el-table-column prop="status" label="状态" width="125">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalQty" label="需求数量" width="100" />
        <el-table-column prop="allocatedQty" label="已分配" width="100" />
        <el-table-column prop="shippedQty" label="已发货" width="100" />
        <el-table-column prop="createdBy" label="创建人" width="120" />
        <el-table-column label="操作" width="350" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="check(row)">检查</el-button>
            <el-button link type="warning" :disabled="!['created', 'partial_allocated'].includes(row.status)" @click="allocate(row)">分配</el-button>
            <el-button link type="primary" :disabled="!['allocated', 'partial_allocated'].includes(row.status)" @click="picking(row)">拣货</el-button>
            <el-button link type="success" :disabled="!['allocated', 'partial_allocated'].includes(row.status)" @click="ship(row)">发货</el-button>
            <el-button link type="primary" @click="openTransactions(row)">流水</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files, Plus, Refresh, Van } from '@element-plus/icons-vue'
import {
  allocateOutboundOrder,
  checkOutboundOrderAvailability,
  createOutboundOrder,
  getOutboundOrders,
  getWarehouseDashboard,
  recommendOutboundPicking,
  shipOutboundOrder
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const loading = ref(false)
const warehouses = ref([])
const orders = ref([])
const query = reactive({
  keyword: '',
  warehouseCode: '',
  status: ''
})

const allocatedCount = computed(() => orders.value.filter(row => ['allocated', 'partial_allocated'].includes(row.status)).length)
const totalDemandQty = computed(() => sum(orders.value, 'totalQty'))
const totalShippedQty = computed(() => sum(orders.value, 'shippedQty'))

onMounted(async () => {
  await loadWarehouses()
  await loadOrders()
})

async function loadWarehouses() {
  try {
    const dashboard = await getWarehouseDashboard()
    warehouses.value = dashboard.warehouses || []
  } catch (error) {
    warehouses.value = []
  }
}

async function loadOrders() {
  loading.value = true
  try {
    orders.value = await getOutboundOrders({ ...query })
  } catch (error) {
    ElMessage.error('出库单查询失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadOrders()
}

async function createSample() {
  try {
    await createOutboundOrder({
      sourceOrderNo: `SO-${Date.now().toString().slice(-6)}`,
      customerName: '上海示例客户',
      warehouseCode: query.warehouseCode || 'WH-EAST-FG',
      lines: [
        {
          itemCode: 'P1001',
          itemName: 'M8 不锈钢螺丝',
          qty: 60
        }
      ],
      operatorName: '仓库主管'
    })
    ElMessage.success('出库单已创建')
    await loadOrders()
  } catch (error) {
    ElMessage.error('出库单创建失败')
  }
}

async function check(row) {
  try {
    const result = await checkOutboundOrderAvailability(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success(result.summary || '可用量检查完成')
  } catch (error) {
    ElMessage.error('可用量检查失败')
  }
}

async function allocate(row) {
  try {
    await allocateOutboundOrder(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success('库存分配完成')
    await loadOrders()
  } catch (error) {
    ElMessage.error('库存分配失败')
  }
}

async function picking(row) {
  try {
    const result = await recommendOutboundPicking(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success(`拣货任务草稿已生成：${result.taskDraft?.draftNo || row.outboundNo}`)
  } catch (error) {
    ElMessage.error('拣货推荐失败')
  }
}

async function ship(row) {
  try {
    await shipOutboundOrder(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success('发货完成，库存已按单据扣减')
    await loadOrders()
  } catch (error) {
    ElMessage.error('发货失败')
  }
}

function openTransactions(row) {
  router.push(`/knowflow/erp/inventory-transactions?sourceBizNo=${encodeURIComponent(row.outboundNo)}`)
}

function countByStatus(status) {
  return orders.value.filter(row => row.status === status).length
}

function sum(rows, key) {
  return rows.reduce((total, row) => total + Number(row?.[key] || 0), 0)
}

function formatQty(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function statusType(status) {
  return {
    created: 'info',
    partial_allocated: 'warning',
    allocated: 'success',
    shipped: 'success',
    cancelled: 'info'
  }[status] || 'info'
}

function statusText(status) {
  return {
    created: '已创建',
    partial_allocated: '部分分配',
    allocated: '已分配',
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

.header-actions,
.flow-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.flow-strip {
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

.flow-strip button.active {
  color: #0f766e;
  background: #ecfeff;
  border-color: #99f6e4;
}

.filter-panel {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 180px 150px auto;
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
  line-height: 1.5;
}

.summary-grid strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 24px;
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

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .filter-panel,
  .summary-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
