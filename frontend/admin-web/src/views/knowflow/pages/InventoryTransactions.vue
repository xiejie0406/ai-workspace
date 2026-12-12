<template>
  <div class="inventory-flow-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>库存流水</h1>
        <p>追踪入库、出库、分配、盘点、调整和任务状态变更，确保每一笔库存余额都有来源依据。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/warehouse')">返回库存台账</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadTransactions">刷新</el-button>
      </div>
    </header>

    <KfListFilterBar @search="loadTransactions" @reset="resetFilters">
      <el-input
        v-model="query.keyword"
        placeholder="搜索流水号、商品、库位、批次、来源单据"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-select v-model="query.warehouseCode" placeholder="仓库" clearable @change="handleSearch">
        <el-option
          v-for="warehouse in warehouses"
          :key="warehouse.warehouseCode"
          :label="warehouse.warehouseName"
          :value="warehouse.warehouseCode"
        />
      </el-select>
      <el-select v-model="query.transactionType" placeholder="流水类型" clearable @change="handleSearch">
        <el-option v-for="item in transactionTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.sourceBizType" placeholder="来源类型" clearable @change="handleSearch">
        <el-option v-for="item in sourceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-input
        v-model="query.sourceBizNo"
        placeholder="来源单号"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <strong>流水明细</strong>
        <span>按发生时间倒序展示，变更前后数量可用于追溯库存余额。</span>
      </div>
      <el-table :data="records" v-loading="loading" height="560" size="small" border>
        <el-table-column prop="transactionNo" label="流水号" min-width="165" fixed />
        <el-table-column prop="transactionType" label="流水类型" width="130">
          <template #default="{ row }">
            <el-tag effect="light">{{ transactionTypeText(row.transactionType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="145" show-overflow-tooltip />
        <el-table-column prop="locationCode" label="库位" width="110" />
        <el-table-column prop="lotNo" label="批次" min-width="125" show-overflow-tooltip />
        <el-table-column prop="changeQty" label="变更数量" width="105">
          <template #default="{ row }">
            <span :class="Number(row.changeQty || 0) < 0 ? 'qty-negative' : 'qty-positive'">{{ row.changeQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="beforeQty" label="变更前" width="95" />
        <el-table-column prop="afterQty" label="变更后" width="95" />
        <el-table-column prop="sourceBizType" label="来源类型" width="130">
          <template #default="{ row }">{{ sourceBizTypeText(row.sourceBizType) }}</template>
        </el-table-column>
        <el-table-column prop="sourceBizNo" label="来源单据" min-width="150" />
        <el-table-column prop="transactionAt" label="发生时间" width="155" />
        <el-table-column prop="remark" label="备注" min-width="260" show-overflow-tooltip />
      </el-table>

      <div class="pager-row">
        <KfTablePagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[20, 50, 100]"
          @update:page-size="loadTransactions"
          @update:current-page="loadTransactions"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import KfTablePagination from '@/components/knowflow/business/KfTablePagination.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Back, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  getInventoryTransactions,
  getWarehouseDashboard
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const warehouses = ref([])
const query = reactive({
  keyword: route.query.keyword || '',
  warehouseCode: route.query.warehouseCode || '',
  transactionType: route.query.transactionType || '',
  sourceBizType: route.query.sourceBizType || '',
  sourceBizNo: route.query.sourceBizNo || '',
  pageNo: 1,
  pageSize: 20
})

const transactionTypeOptions = [
  { label: '入库收货', value: 'inbound_receive' },
  { label: '入库上架', value: 'inbound_putaway' },
  { label: '出库分配', value: 'outbound_allocate' },
  { label: '出库发货', value: 'outbound_ship' },
  { label: '库存调整', value: 'inventory_adjustment' },
  { label: '库存盘点', value: 'inventory_count' },
  { label: '任务确认', value: 'task_confirmed' },
  { label: '任务开始', value: 'task_started' },
  { label: '任务完成', value: 'task_completed' },
  { label: '任务取消', value: 'task_cancelled' }
]

const sourceTypeOptions = [
  { label: '入库单', value: 'inbound_order' },
  { label: '出库单', value: 'outbound_order' },
  { label: '仓库任务', value: 'warehouse_task' },
  { label: '库存调整', value: 'inventory_adjustment' },
  { label: '库存盘点', value: 'inventory_count' }
]

const positiveQty = computed(() =>
  records.value
    .map(row => Number(row.changeQty || 0))
    .filter(value => value > 0)
    .reduce((sum, value) => sum + value, 0)
)

const negativeQty = computed(() =>
  records.value
    .map(row => Number(row.changeQty || 0))
    .filter(value => value < 0)
    .reduce((sum, value) => sum + value, 0)
)

const sourceCount = computed(() => new Set(records.value.map(row => row.sourceBizNo).filter(Boolean)).size)

onMounted(async () => {
  await Promise.all([loadWarehouses(), loadTransactions()])
})

async function loadWarehouses() {
  try {
    const dashboard = await getWarehouseDashboard()
    warehouses.value = dashboard.warehouses || []
  } catch (error) {
    warehouses.value = []
  }
}

async function loadTransactions() {
  loading.value = true
  try {
    const data = await getInventoryTransactions({ ...query })
    records.value = data.records || []
    total.value = data.total || 0
  } catch (error) {
    ElMessage.error('库存流水查询失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNo = 1
  loadTransactions()
}

function resetFilters() {
  query.keyword = ''
  query.warehouseCode = ''
  query.transactionType = ''
  query.sourceBizType = ''
  query.sourceBizNo = ''
  query.pageNo = 1
  loadTransactions()
}

function transactionTypeText(type) {
  return transactionTypeOptions.find(item => item.value === type)?.label || type || '-'
}

function sourceBizTypeText(type) {
  return sourceTypeOptions.find(item => item.value === type)?.label || type || '-'
}
</script>

<style scoped>
.inventory-flow-page {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.filter-panel,
.table-panel,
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

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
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

.filter-panel {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 160px 150px 140px 160px auto;
  gap: 10px;
  padding: 12px;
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

.qty-positive {
  color: #047857;
  font-weight: 700;
}

.qty-negative {
  color: #b91c1c;
  font-weight: 700;
}

.pager-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-panel {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
