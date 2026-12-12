<template>
  <div class="production-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产管理</span>
        <h1>生产订单</h1>
        <p>承接订单池和齐套检查结果，确认成品、计划数量、BOM 版本、工艺路线和计划周期后下达生产。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Calendar" @click="router.push('/knowflow/erp/planning')">订单池</el-button>
        <el-button :icon="Operation" @click="router.push('/knowflow/erp/material-readiness')">齐套检查</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增生产订单</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button v-for="step in flowSteps" :key="step.path" :class="{ active: step.path === '/knowflow/erp/production-orders' }" @click="router.push(step.path)">
        <span>{{ step.no }}</span>
        <strong>{{ step.label }}</strong>
        <small>{{ step.hint }}</small>
      </button>
    </section>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索生产订单、销售订单、客户、成品" clearable />
      <el-select v-model="filters.status" placeholder="状态" clearable>
        <el-option v-for="item in productionStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.readinessStatus" placeholder="齐套状态" clearable>
        <el-option label="可排产" value="可排产" />
        <el-option label="有风险" value="有风险" />
        <el-option label="阻塞" value="阻塞" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>生产订单列表</strong>
          <span>只有订单池齐套通过或风险已确认的需求，才进入生产订单并拆分工单。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="productionOrderNo" label="生产订单" min-width="145" fixed />
        <el-table-column prop="sourceSalesOrder" label="来源销售订单" min-width="145" />
        <el-table-column prop="customer" label="客户" min-width="120" show-overflow-tooltip />
        <el-table-column prop="productName" label="成品商品" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="product-cell">
              <strong>{{ row.productName }}</strong>
              <small>{{ row.productCode }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="plannedQty" label="计划数量" width="105">
          <template #default="{ row }">{{ row.plannedQty }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="completedQty" label="已完工" width="100" />
        <el-table-column prop="bomVersion" label="BOM 版本" width="125" />
        <el-table-column prop="routing" label="工艺路线" width="140" />
        <el-table-column prop="plannedStart" label="计划开始" width="112" />
        <el-table-column prop="plannedFinish" label="计划完成" width="112" />
        <el-table-column prop="readinessStatus" label="齐套状态" width="105">
          <template #default="{ row }"><el-tag :type="readinessTag(row.readinessStatus)" effect="light">{{ row.readinessStatus }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ productionStatusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" @click="generateWorkOrders(row)">生成工单</el-button>
            <el-button link @click="router.push({ path: '/knowflow/erp/work-orders', query: { productionOrderNo: row.productionOrderNo } })">工单</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="生产订单详情" size="460px">
      <div v-if="currentRow" class="detail-list">
        <article><span>来源链路</span><strong>{{ currentRow.sourceSalesOrder }} -> 订单池 {{ currentRow.sourceOrderPoolNo }} -> 齐套 {{ currentRow.readinessStatus }}</strong></article>
        <article><span>成品商品</span><strong>{{ currentRow.productCode }} {{ currentRow.productName }}</strong></article>
        <article><span>计划数量</span><strong>{{ currentRow.plannedQty }} {{ currentRow.unit }}，已完工 {{ currentRow.completedQty }}</strong></article>
        <article><span>BOM 与工艺</span><strong>{{ currentRow.bomVersion }} / {{ currentRow.routing }}</strong></article>
        <article><span>计划周期</span><strong>{{ currentRow.plannedStart }} 至 {{ currentRow.plannedFinish }}</strong></article>
        <article><span>工单数量</span><strong>{{ relatedWorkOrders.length }} 个</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="760px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="来源销售订单"><el-input v-model="form.sourceSalesOrder" /></el-form-item>
          <el-form-item label="客户"><el-input v-model="form.customer" /></el-form-item>
          <el-form-item label="成品商品">
            <el-select v-model="form.productCode" filterable @change="fillProductFields(form, form.productCode)">
              <el-option v-for="item in productionItems" :key="item.productCode" :label="`${item.productCode} ${item.productName}`" :value="item.productCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="计划数量"><el-input-number v-model="form.plannedQty" :min="1" controls-position="right" /></el-form-item>
          <el-form-item label="BOM 版本"><el-input v-model="form.bomVersion" /></el-form-item>
          <el-form-item label="工艺路线"><el-input v-model="form.routing" /></el-form-item>
          <el-form-item label="计划开始"><el-date-picker v-model="form.plannedStart" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item label="计划完成"><el-date-picker v-model="form.plannedFinish" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item label="齐套状态">
            <el-select v-model="form.readinessStatus">
              <el-option label="可排产" value="可排产" />
              <el-option label="有风险" value="有风险" />
              <el-option label="阻塞" value="阻塞" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in productionStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRow">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Calendar, Operation, Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  createWorkOrdersFromProductionOrder,
  fillProductFields,
  nextProductionNo,
  productionItems,
  productionState,
  productionStatusOptions,
  productionStatusText,
  statusTag,
  upsertByKey
} from '@/components/knowflow/mock/erpProduction.js'

const router = useRouter()
const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增生产订单')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  status: '',
  readinessStatus: ''
})

const emptyForm = {
  productionOrderNo: '',
  sourceSalesOrder: '',
  sourceOrderPoolNo: '',
  readinessStatus: '可排产',
  customer: '',
  productCode: 'FG-PUMP-120',
  productName: '智能循环泵 P120',
  plannedQty: 1,
  completedQty: 0,
  unit: '台',
  bomVersion: 'BOM-V3.2',
  routing: 'ROUTE-PUMP-A',
  plannedStart: '2026-05-06',
  plannedFinish: '2026-05-12',
  status: 'ready',
  workOrderCount: 0,
  remark: ''
}
const form = reactive({ ...emptyForm })

const flowSteps = [
  { no: '01', label: '订单池', hint: '销售需求', path: '/knowflow/erp/planning' },
  { no: '02', label: '齐套检查', hint: '资料/物料', path: '/knowflow/erp/material-readiness' },
  { no: '03', label: '生产订单', hint: '下达生产', path: '/knowflow/erp/production-orders' },
  { no: '04', label: '工单管理', hint: '工序派工', path: '/knowflow/erp/work-orders' },
  { no: '05', label: '工序报工', hint: '良品/工时', path: '/knowflow/erp/operation-reports' },
  { no: '06', label: '完工入库', hint: '成品入库', path: '/knowflow/erp/finished-goods-receipt' }
]

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return productionState.productionOrders.filter(row => {
    const text = [row.productionOrderNo, row.sourceSalesOrder, row.customer, row.productCode, row.productName].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.status || row.status === filters.status) &&
      (!filters.readinessStatus || row.readinessStatus === filters.readinessStatus)
  })
})

const relatedWorkOrders = computed(() =>
  currentRow.value
    ? productionState.workOrders.filter(row => row.productionOrderNo === currentRow.value.productionOrderNo)
    : []
)

const summaryCards = computed(() => [
  { label: '生产订单', value: productionState.productionOrders.length, hint: '齐套后下达' },
  { label: '已下达', value: productionState.productionOrders.filter(row => ['released', 'processing'].includes(row.status)).length, hint: '可拆工单或已开工' },
  { label: '已完成', value: productionState.productionOrders.filter(row => row.status === 'completed').length, hint: '可进入完工入库' },
  { label: '风险确认', value: productionState.productionOrders.filter(row => row.readinessStatus === '有风险').length, hint: '来自齐套风险确认' }
])

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  filters.readinessStatus = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { productionOrderNo: nextProductionNo('MO') })
  formTitle.value = '新增生产订单'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.productionOrderNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  fillProductFields(form, form.productCode)
  if (!form.sourceOrderPoolNo) form.sourceOrderPoolNo = form.sourceSalesOrder
  upsertByKey(productionState.productionOrders, form, 'productionOrderNo')
  formVisible.value = false
  ElMessage.success('生产订单已保存')
}

function generateWorkOrders(row) {
  const rows = createWorkOrdersFromProductionOrder(row)
  if (!rows.length) {
    ElMessage.warning('请先维护有效工艺路线。')
    return
  }
  ElMessage.success(`已准备 ${rows.length} 个工单`)
  router.push({ path: '/knowflow/erp/work-orders', query: { productionOrderNo: row.productionOrderNo } })
}

function readinessTag(value) {
  if (value === '可排产') return 'success'
  if (value === '有风险') return 'warning'
  return 'danger'
}
</script>

<style scoped>
.production-page {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.flow-strip,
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

.flow-strip {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 8px;
  padding: 10px;
}

.flow-strip button {
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr);
  gap: 2px 8px;
  min-height: 58px;
  padding: 10px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.flow-strip button.active {
  background: #ecfdf5;
  border-color: #14b8a6;
}

.flow-strip span {
  grid-row: span 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  color: #0f766e;
  font-weight: 800;
  background: #d1fae5;
  border-radius: 8px;
}

.flow-strip small {
  color: #64748b;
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
  grid-template-columns: minmax(260px, 1fr) 150px 140px auto;
  gap: 10px;
  padding: 12px;
}

.table-panel {
  min-width: 0;
  padding: 12px;
}

.panel-title {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.product-cell strong,
.product-cell small {
  display: block;
}

.product-cell small {
  color: #64748b;
  font-size: 12px;
}

.detail-list {
  display: grid;
  gap: 10px;
}

.detail-list article {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.detail-list span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.detail-list strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .flow-strip,
  .summary-grid,
  .filter-panel,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
