<template>
  <div class="production-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产管理</span>
        <h1>工序报工</h1>
        <p>记录工单执行结果，包括良品、不良、工时、设备、异常原因和质检状态，并回写工单进度。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/work-orders')">工单管理</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateFromQuery">新增报工</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button v-for="step in flowSteps" :key="step.path" :class="{ active: step.path === '/knowflow/erp/operation-reports' }" @click="router.push(step.path)">
        <span>{{ step.no }}</span>
        <strong>{{ step.label }}</strong>
        <small>{{ step.hint }}</small>
      </button>
    </section>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索报工单、工单、生产订单、工序、设备" clearable />
      <el-select v-model="filters.workOrderNo" placeholder="工单" clearable>
        <el-option v-for="workOrder in productionState.workOrders" :key="workOrder.workOrderNo" :label="workOrder.workOrderNo" :value="workOrder.workOrderNo" />
      </el-select>
      <el-select v-model="filters.qualityStatus" placeholder="质检状态" clearable>
        <el-option v-for="item in reportQualityOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>报工记录</strong>
          <span>报工确认后累计到工单已报工数量；末工序合格数量可生成完工入库入口。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="reportNo" label="报工单号" min-width="145" fixed />
        <el-table-column prop="workOrderNo" label="工单" min-width="160" />
        <el-table-column prop="productionOrderNo" label="生产订单" min-width="135" />
        <el-table-column prop="operation" label="工序" min-width="120" />
        <el-table-column prop="goodQty" label="良品" width="85" />
        <el-table-column prop="badQty" label="不良" width="85">
          <template #default="{ row }"><span :class="Number(row.badQty || 0) > 0 ? 'qty-danger' : 'qty-ok'">{{ row.badQty }}</span></template>
        </el-table-column>
        <el-table-column prop="laborHours" label="工时" width="85" />
        <el-table-column prop="equipment" label="设备" min-width="120" />
        <el-table-column prop="exceptionReason" label="异常原因" min-width="210" show-overflow-tooltip />
        <el-table-column prop="qualityStatus" label="质检状态" width="108">
          <template #default="{ row }"><el-tag :type="statusTag(row.qualityStatus)" effect="light">{{ qualityStatusText(row.qualityStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="报工状态" width="100">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ reportStatusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="reportTime" label="报工时间" width="145" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" :disabled="row.status === 'confirmed'" @click="confirmReport(row)">确认</el-button>
            <el-button link @click="createReceipt(row)">完工入库</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="报工详情" size="440px">
      <div v-if="currentRow" class="detail-list">
        <article><span>来源工单</span><strong>{{ currentRow.workOrderNo }} / {{ currentRow.operation }}</strong></article>
        <article><span>数量</span><strong>良品 {{ currentRow.goodQty }}，不良 {{ currentRow.badQty }}</strong></article>
        <article><span>工时与设备</span><strong>{{ currentRow.laborHours }} 小时 / {{ currentRow.equipment }}</strong></article>
        <article><span>质检状态</span><strong>{{ qualityStatusText(currentRow.qualityStatus) }}</strong></article>
        <article><span>异常原因</span><strong>{{ currentRow.exceptionReason || '无' }}</strong></article>
        <article><span>报工人</span><strong>{{ currentRow.operator }}，{{ currentRow.reportTime }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="720px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="工单">
            <el-select v-model="form.workOrderNo" filterable @change="fillWorkOrder">
              <el-option v-for="workOrder in productionState.workOrders" :key="workOrder.workOrderNo" :label="`${workOrder.workOrderNo} ${workOrder.operation}`" :value="workOrder.workOrderNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="生产订单"><el-input v-model="form.productionOrderNo" /></el-form-item>
          <el-form-item label="工序"><el-input v-model="form.operation" /></el-form-item>
          <el-form-item label="设备"><el-input v-model="form.equipment" /></el-form-item>
          <el-form-item label="良品"><el-input-number v-model="form.goodQty" :min="0" controls-position="right" /></el-form-item>
          <el-form-item label="不良"><el-input-number v-model="form.badQty" :min="0" controls-position="right" /></el-form-item>
          <el-form-item label="工时"><el-input-number v-model="form.laborHours" :min="0" :precision="1" controls-position="right" /></el-form-item>
          <el-form-item label="报工人"><el-input v-model="form.operator" /></el-form-item>
          <el-form-item label="报工时间"><el-input v-model="form.reportTime" /></el-form-item>
          <el-form-item label="质检状态">
            <el-select v-model="form.qualityStatus">
              <el-option v-for="item in reportQualityOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="报工状态">
            <el-select v-model="form.status">
              <el-option label="已提交" value="submitted" />
              <el-option label="已确认" value="confirmed" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="异常原因"><el-input v-model="form.exceptionReason" type="textarea" :rows="3" /></el-form-item>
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
  createReceiptFromProductionOrder,
  nextProductionNo,
  productionState,
  qualityStatusText,
  refreshWorkOrderProgress,
  reportQualityOptions,
  statusTag,
  upsertByKey
} from '@/components/knowflow/mock/erpProduction.js'

const route = useRoute()
const router = useRouter()
const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增报工')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  workOrderNo: '',
  qualityStatus: ''
})

const emptyForm = {
  reportNo: '',
  workOrderNo: '',
  productionOrderNo: '',
  operation: '',
  operator: '操作员',
  reportTime: '2026-05-04 18:00',
  goodQty: 0,
  badQty: 0,
  laborHours: 0,
  equipment: '',
  exceptionReason: '',
  qualityStatus: 'pending',
  status: 'submitted'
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
  return productionState.reports.filter(row => {
    const text = [row.reportNo, row.workOrderNo, row.productionOrderNo, row.operation, row.equipment].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.workOrderNo || row.workOrderNo === filters.workOrderNo) &&
      (!filters.qualityStatus || row.qualityStatus === filters.qualityStatus)
  })
})

const summaryCards = computed(() => [
  { label: '报工单', value: productionState.reports.length, hint: '工序执行记录' },
  { label: '良品合计', value: productionState.reports.reduce((sum, row) => sum + Number(row.goodQty || 0), 0), hint: '按当前记录汇总' },
  { label: '不良合计', value: productionState.reports.reduce((sum, row) => sum + Number(row.badQty || 0), 0), hint: '需质检闭环' },
  { label: '待质检', value: productionState.reports.filter(row => row.qualityStatus === 'pending').length, hint: '过程或成品检验' }
])

onMounted(applyRouteQuery)
watch(() => route.query, applyRouteQuery)

function applyRouteQuery() {
  const workOrderNo = route.query.workOrderNo
  if (typeof workOrderNo === 'string') {
    filters.workOrderNo = workOrderNo
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.workOrderNo = ''
  filters.qualityStatus = ''
}

function openCreateFromQuery() {
  const workOrderNo = typeof route.query.workOrderNo === 'string' ? route.query.workOrderNo : filters.workOrderNo
  Object.assign(form, cloneRow(emptyForm), { reportNo: nextProductionNo('REP'), workOrderNo: workOrderNo || '' })
  if (form.workOrderNo) fillWorkOrder()
  formTitle.value = '新增报工'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.reportNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  upsertByKey(productionState.reports, form, 'reportNo')
  refreshWorkOrderProgress(form.workOrderNo)
  formVisible.value = false
  ElMessage.success('报工记录已保存')
}

function confirmReport(row) {
  row.status = 'confirmed'
  refreshWorkOrderProgress(row.workOrderNo)
  ElMessage.success('报工已确认并回写工单进度')
}

function createReceipt(row) {
  const order = productionState.productionOrders.find(item => item.productionOrderNo === row.productionOrderNo)
  if (!order) {
    ElMessage.warning('未找到来源生产订单。')
    return
  }
  const receipt = createReceiptFromProductionOrder(order)
  receipt.sourceReportNo = row.reportNo
  if (!receipt.completedQty) receipt.completedQty = row.goodQty
  ElMessage.success(`已准备完工入库单 ${receipt.receiptNo}`)
  router.push({ path: '/knowflow/erp/finished-goods-receipt', query: { productionOrderNo: row.productionOrderNo } })
}

function fillWorkOrder() {
  const workOrder = productionState.workOrders.find(row => row.workOrderNo === form.workOrderNo)
  if (!workOrder) return
  form.productionOrderNo = workOrder.productionOrderNo
  form.operation = workOrder.operation
  form.equipment = workOrder.resource.split('/').at(-1)?.trim() || workOrder.resource
  form.goodQty = Math.max(Number(workOrder.plannedQty || 0) - Number(workOrder.reportedQty || 0), 0)
}

function reportStatusText(value) {
  return { submitted: '已提交', confirmed: '已确认' }[value] || value || '-'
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
  grid-template-columns: minmax(260px, 1fr) 160px 140px auto;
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

.qty-danger {
  color: #b91c1c;
  font-weight: 800;
}

.qty-ok {
  color: #047857;
  font-weight: 700;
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
