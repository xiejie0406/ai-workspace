<template>
  <div class="production-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产管理</span>
        <h1>工单管理</h1>
        <p>生产订单按工艺路线拆解为工序工单，明确设备/资源、计划数量、已报工数量和执行状态。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/production-orders')">生产订单</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增工单</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button v-for="step in flowSteps" :key="step.path" :class="{ active: step.path === '/knowflow/erp/work-orders' }" @click="router.push(step.path)">
        <span>{{ step.no }}</span>
        <strong>{{ step.label }}</strong>
        <small>{{ step.hint }}</small>
      </button>
    </section>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索工单、生产订单、工序、设备" clearable />
      <el-select v-model="filters.productionOrderNo" placeholder="生产订单" clearable>
        <el-option v-for="order in productionState.productionOrders" :key="order.productionOrderNo" :label="order.productionOrderNo" :value="order.productionOrderNo" />
      </el-select>
      <el-select v-model="filters.status" placeholder="状态" clearable>
        <el-option v-for="item in workOrderStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>工单列表</strong>
          <span>工单是报工入口，报工会回写已报工数量和生产订单进度。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="workOrderNo" label="工单号" min-width="160" fixed />
        <el-table-column prop="productionOrderNo" label="生产订单" min-width="145" />
        <el-table-column prop="operation" label="工序" min-width="125" />
        <el-table-column prop="resource" label="设备/资源" min-width="180" show-overflow-tooltip />
        <el-table-column prop="plannedQty" label="计划数量" width="100" />
        <el-table-column prop="reportedQty" label="已报工数量" width="112" />
        <el-table-column label="进度" width="160">
          <template #default="{ row }">
            <el-progress :percentage="progress(row)" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column prop="plannedStart" label="计划开始" width="145" />
        <el-table-column prop="plannedFinish" label="计划完成" width="145" />
        <el-table-column prop="qualityGate" label="质检节点" min-width="130" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ workOrderStatusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="245" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" @click="reportWork(row)">报工</el-button>
            <el-button link @click="router.push({ path: '/knowflow/erp/operation-reports', query: { workOrderNo: row.workOrderNo } })">报工记录</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="工单详情" size="440px">
      <div v-if="currentRow" class="detail-list">
        <article><span>来源生产订单</span><strong>{{ currentRow.productionOrderNo }}</strong></article>
        <article><span>工序与资源</span><strong>{{ currentRow.operationNo }} {{ currentRow.operation }} / {{ currentRow.resource }}</strong></article>
        <article><span>数量进度</span><strong>计划 {{ currentRow.plannedQty }}，已报工 {{ currentRow.reportedQty }}，进度 {{ progress(currentRow) }}%</strong></article>
        <article><span>计划周期</span><strong>{{ currentRow.plannedStart }} 至 {{ currentRow.plannedFinish }}</strong></article>
        <article><span>质检节点</span><strong>{{ currentRow.qualityGate }}</strong></article>
        <article><span>关联报工</span><strong>{{ relatedReports.length }} 条</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="720px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="生产订单">
            <el-select v-model="form.productionOrderNo" filterable>
              <el-option v-for="order in productionState.productionOrders" :key="order.productionOrderNo" :label="`${order.productionOrderNo} ${order.productName}`" :value="order.productionOrderNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="工序"><el-input v-model="form.operation" /></el-form-item>
          <el-form-item label="工序号"><el-input v-model="form.operationNo" /></el-form-item>
          <el-form-item label="设备/资源"><el-input v-model="form.resource" /></el-form-item>
          <el-form-item label="计划数量"><el-input-number v-model="form.plannedQty" :min="1" controls-position="right" /></el-form-item>
          <el-form-item label="已报工数量"><el-input-number v-model="form.reportedQty" :min="0" controls-position="right" /></el-form-item>
          <el-form-item label="计划开始"><el-input v-model="form.plannedStart" /></el-form-item>
          <el-form-item label="计划完成"><el-input v-model="form.plannedFinish" /></el-form-item>
          <el-form-item label="质检节点"><el-input v-model="form.qualityGate" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in workOrderStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>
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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  nextProductionNo,
  productionState,
  statusTag,
  upsertByKey,
  workOrderStatusOptions,
  workOrderStatusText
} from '@/components/knowflow/mock/erpProduction.js'

const route = useRoute()
const router = useRouter()
const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增工单')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  productionOrderNo: '',
  status: ''
})

const emptyForm = {
  workOrderNo: '',
  productionOrderNo: 'MO-202605-001',
  operationNo: '010',
  operation: '',
  resource: '',
  plannedQty: 1,
  reportedQty: 0,
  plannedStart: '2026-05-06 08:00',
  plannedFinish: '2026-05-06 18:00',
  status: 'released',
  qualityGate: '过程检验',
  operator: '待派工'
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
  return productionState.workOrders.filter(row => {
    const text = [row.workOrderNo, row.productionOrderNo, row.operation, row.resource].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.productionOrderNo || row.productionOrderNo === filters.productionOrderNo) &&
      (!filters.status || row.status === filters.status)
  })
})

const relatedReports = computed(() =>
  currentRow.value
    ? productionState.reports.filter(row => row.workOrderNo === currentRow.value.workOrderNo)
    : []
)

const summaryCards = computed(() => [
  { label: '工单数', value: productionState.workOrders.length, hint: '来自生产订单拆解' },
  { label: '生产中', value: productionState.workOrders.filter(row => row.status === 'processing').length, hint: '已有报工进度' },
  { label: '待开工', value: productionState.workOrders.filter(row => ['waiting', 'released'].includes(row.status)).length, hint: '需要派工或开工' },
  { label: '已完成', value: productionState.workOrders.filter(row => row.status === 'completed').length, hint: '可进入后续工序' }
])

onMounted(applyRouteQuery)
watch(() => route.query, applyRouteQuery)

function applyRouteQuery() {
  const productionOrderNo = route.query.productionOrderNo
  if (typeof productionOrderNo === 'string') {
    filters.productionOrderNo = productionOrderNo
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.productionOrderNo = ''
  filters.status = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { workOrderNo: nextProductionNo('WO') })
  formTitle.value = '新增工单'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.workOrderNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  upsertByKey(productionState.workOrders, form, 'workOrderNo')
  formVisible.value = false
  ElMessage.success('工单已保存')
}

function reportWork(row) {
  router.push({ path: '/knowflow/erp/operation-reports', query: { workOrderNo: row.workOrderNo } })
}

function progress(row) {
  if (!row.plannedQty) return 0
  return Math.min(100, Math.round((Number(row.reportedQty || 0) / Number(row.plannedQty)) * 100))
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
  margin-bottom: 12px;
}

.panel-title span {
  display: block;
  margin-top: 4px;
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
