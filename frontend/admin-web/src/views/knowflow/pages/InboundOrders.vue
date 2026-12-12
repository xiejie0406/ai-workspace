<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>入库单</h1>
        <p>承接采购到货、生产完工和库存调拨转入，按收货、质检、上架形成库存增加流水。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadOrders">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="createSample">新建入库单</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button @click="router.push('/knowflow/erp/available-quantity')">可用量检查</button>
      <button class="active">入库单</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">收货 / 上架流水</button>
      <button @click="router.push('/knowflow/erp/warehouse')">台账增加</button>
    </section>

    <section class="filter-panel">
      <el-input v-model="query.keyword" placeholder="入库单 / 来源单 / 供应商" clearable @keyup.enter="handleSearch" @clear="handleSearch" />
      <el-select v-model="query.warehouseCode" placeholder="仓库" clearable @change="handleSearch">
        <el-option v-for="warehouse in warehouses" :key="warehouse.warehouseCode" :label="warehouse.warehouseName" :value="warehouse.warehouseCode" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable @change="handleSearch">
        <el-option label="已创建" value="created" />
        <el-option label="已收货" value="received" />
        <el-option label="质检通过" value="quality_passed" />
        <el-option label="质检待处理" value="quality_hold" />
        <el-option label="已完成" value="completed" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
    </section>

    <section class="summary-grid">
      <article>
        <span>待收货</span>
        <strong>{{ countByStatus('created') }}</strong>
        <small>供应商、生产或调拨来源已创建，尚未进入实物收货。</small>
      </article>
      <article>
        <span>待质检 / 上架</span>
        <strong>{{ qualityAndPutawayCount }}</strong>
        <small>已收货批次需通过质检或上架任务后才增加可用库存。</small>
      </article>
      <article>
        <span>入库计划数</span>
        <strong>{{ formatQty(totalPlanQty) }}</strong>
        <small>当前筛选条件下的入库单计划数量合计。</small>
      </article>
      <article>
        <span>已收数量</span>
        <strong>{{ formatQty(totalReceivedQty) }}</strong>
        <small>已完成收货登记，后续通过上架写入库存流水。</small>
      </article>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>入库单列表</strong>
        <span>入口先展示单据闭环，后续可继续细化采购到货、生产完工和调拨转入来源。</span>
      </div>
      <el-table :data="orders" v-loading="loading" height="520" size="small" border>
        <el-table-column prop="inboundNo" label="入库单号" min-width="165" fixed />
        <el-table-column prop="sourceOrderNo" label="来源单据" min-width="150" />
        <el-table-column prop="supplierName" label="供应商 / 来源" min-width="150" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="入库仓库" min-width="135" />
        <el-table-column prop="status" label="状态" width="125">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalQty" label="计划数量" width="100" />
        <el-table-column prop="receivedQty" label="已收数量" width="100" />
        <el-table-column prop="acceptedQty" label="合格数量" width="100" />
        <el-table-column prop="rejectedQty" label="不合格" width="100" />
        <el-table-column prop="qualityRequired" label="需质检" width="90">
          <template #default="{ row }">{{ row.qualityRequired ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人" width="120" />
        <el-table-column label="操作" width="320" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 'created'" @click="receive(row)">收货</el-button>
            <el-button link type="warning" :disabled="row.status !== 'received'" @click="quality(row)">质检</el-button>
            <el-button link type="primary" :disabled="!['received', 'quality_passed', 'quality_hold'].includes(row.status)" @click="putaway(row)">上架推荐</el-button>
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
  createInboundOrder,
  getInboundOrders,
  getWarehouseDashboard,
  qualityCheckInboundOrder,
  receiveInboundOrder,
  recommendInboundPutaway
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

const qualityAndPutawayCount = computed(() => orders.value.filter(row => ['received', 'quality_passed', 'quality_hold'].includes(row.status)).length)
const totalPlanQty = computed(() => sum(orders.value, 'totalQty'))
const totalReceivedQty = computed(() => sum(orders.value, 'receivedQty'))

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
    orders.value = await getInboundOrders({ ...query })
  } catch (error) {
    ElMessage.error('入库单查询失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadOrders()
}

async function createSample() {
  try {
    await createInboundOrder({
      sourceOrderNo: `PO-${Date.now().toString().slice(-6)}`,
      supplierName: '华东示例供应商',
      warehouseCode: query.warehouseCode || 'WH-EAST-RM',
      qualityRequired: true,
      lines: [
        {
          itemCode: 'MAT-001',
          itemName: '生产用紧固件套包',
          qty: 100,
          lotNo: `LOT${Date.now()}`
        }
      ],
      operatorName: '仓库主管'
    })
    ElMessage.success('入库单已创建')
    await loadOrders()
  } catch (error) {
    ElMessage.error('入库单创建失败')
  }
}

async function receive(row) {
  try {
    await receiveInboundOrder(row.inboundNo, { operatorName: '入库员' })
    ElMessage.success('收货完成')
    await loadOrders()
  } catch (error) {
    ElMessage.error('收货失败')
  }
}

async function quality(row) {
  try {
    await qualityCheckInboundOrder(row.inboundNo, {
      rejectedQty: 0,
      reason: '来料外观和数量核验通过。',
      operatorName: '质检员'
    })
    ElMessage.success('质检完成')
    await loadOrders()
  } catch (error) {
    ElMessage.error('质检失败')
  }
}

async function putaway(row) {
  try {
    const result = await recommendInboundPutaway(row.inboundNo, { operatorName: '仓库主管' })
    ElMessage.success(`上架任务草稿已生成：${result.taskDraft?.draftNo || row.inboundNo}`)
    await loadOrders()
  } catch (error) {
    ElMessage.error('上架推荐失败')
  }
}

function openTransactions(row) {
  router.push(`/knowflow/erp/inventory-transactions?sourceBizNo=${encodeURIComponent(row.inboundNo)}`)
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
    received: 'warning',
    quality_passed: 'success',
    quality_hold: 'warning',
    completed: 'success',
    cancelled: 'info'
  }[status] || 'info'
}

function statusText(status) {
  return {
    created: '已创建',
    received: '已收货',
    quality_passed: '质检通过',
    quality_hold: '质检待处理',
    completed: '已完成',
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
