<template>
  <div class="production-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产管理</span>
        <h1>完工入库</h1>
        <p>承接末工序报工和成品检验结果，先形成完工入库入口；库存台账更新由后续库存单据联动。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/operation-reports')">工序报工</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateFromQuery">新增入库单</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button v-for="step in flowSteps" :key="step.path" :class="{ active: step.path === '/knowflow/erp/finished-goods-receipt' }" @click="router.push(step.path)">
        <span>{{ step.no }}</span>
        <strong>{{ step.label }}</strong>
        <small>{{ step.hint }}</small>
      </button>
    </section>

    <section class="handoff-panel">
      <div>
        <strong>库存联动边界</strong>
        <p>完工入库确认后，单据状态会进入“待库存联动”。后续由库存入库单、库存流水和库存台账完成真实数量更新，避免在生产页面直接修改库存。</p>
      </div>
      <el-button @click="router.push('/knowflow/erp/warehouse')">查看库存台账</el-button>
    </section>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.hint }}</small>
      </article>
    </section>

    <section class="filter-panel">
      <el-input v-model="filters.keyword" placeholder="搜索入库单、生产订单、成品、批次" clearable />
      <el-select v-model="filters.productionOrderNo" placeholder="生产订单" clearable>
        <el-option v-for="order in productionState.productionOrders" :key="order.productionOrderNo" :label="order.productionOrderNo" :value="order.productionOrderNo" />
      </el-select>
      <el-select v-model="filters.receiptStatus" placeholder="入库状态" clearable>
        <el-option v-for="item in receiptStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>完工入库单</strong>
          <span>入库单保留生产订单、批次、完工数量、仓库、质检结果和库存联动状态。</span>
        </div>
      </div>
      <el-table :data="filteredRows" height="520" size="small" border>
        <el-table-column prop="receiptNo" label="完工入库单" min-width="150" fixed />
        <el-table-column prop="productionOrderNo" label="生产订单" min-width="140" />
        <el-table-column prop="sourceReportNo" label="来源报工" min-width="130" />
        <el-table-column prop="productName" label="商品" min-width="175" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="product-cell">
              <strong>{{ row.productName }}</strong>
              <small>{{ row.productCode }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="lotNo" label="批次" min-width="165" />
        <el-table-column prop="completedQty" label="完工数量" width="100" />
        <el-table-column prop="warehouse" label="入库仓库" width="115" />
        <el-table-column prop="location" label="库位" width="105" />
        <el-table-column prop="qualityResult" label="质检结果" width="108">
          <template #default="{ row }"><el-tag :type="statusTag(row.qualityResult)" effect="light">{{ qualityStatusText(row.qualityResult) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="receiptStatus" label="入库状态" width="120">
          <template #default="{ row }"><el-tag :type="statusTag(row.receiptStatus)" effect="light">{{ receiptStatusText(row.receiptStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="receiptDate" label="入库日期" width="112" />
        <el-table-column label="操作" width="235" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" :disabled="row.receiptStatus === 'completed'" @click="confirmReceipt(row)">确认入口</el-button>
            <el-button link @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-drawer v-model="detailVisible" title="完工入库详情" size="450px">
      <div v-if="currentRow" class="detail-list">
        <article><span>来源链路</span><strong>{{ currentRow.productionOrderNo }} -> {{ currentRow.sourceReportNo || '末工序报工' }} -> {{ currentRow.receiptNo }}</strong></article>
        <article><span>成品与批次</span><strong>{{ currentRow.productCode }} {{ currentRow.productName }} / {{ currentRow.lotNo }}</strong></article>
        <article><span>数量与仓库</span><strong>{{ currentRow.completedQty }}，{{ currentRow.warehouse }} {{ currentRow.location }}</strong></article>
        <article><span>质检结果</span><strong>{{ qualityStatusText(currentRow.qualityResult) }}</strong></article>
        <article><span>入库状态</span><strong>{{ receiptStatusText(currentRow.receiptStatus) }}</strong></article>
        <article><span>库存处理</span><strong>库存台账更新由库存入库单和库存流水承接。</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="720px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="生产订单">
            <el-select v-model="form.productionOrderNo" filterable @change="fillProductionOrder">
              <el-option v-for="order in productionState.productionOrders" :key="order.productionOrderNo" :label="`${order.productionOrderNo} ${order.productName}`" :value="order.productionOrderNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源报工"><el-input v-model="form.sourceReportNo" /></el-form-item>
          <el-form-item label="商品编码"><el-input v-model="form.productCode" /></el-form-item>
          <el-form-item label="商品名称"><el-input v-model="form.productName" /></el-form-item>
          <el-form-item label="批次"><el-input v-model="form.lotNo" /></el-form-item>
          <el-form-item label="完工数量"><el-input-number v-model="form.completedQty" :min="0" controls-position="right" /></el-form-item>
          <el-form-item label="入库仓库"><el-input v-model="form.warehouse" /></el-form-item>
          <el-form-item label="库位"><el-input v-model="form.location" /></el-form-item>
          <el-form-item label="质检结果">
            <el-select v-model="form.qualityResult">
              <el-option v-for="item in reportQualityOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库状态">
            <el-select v-model="form.receiptStatus">
              <el-option v-for="item in receiptStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库日期"><el-date-picker v-model="form.receiptDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item label="负责人"><el-input v-model="form.owner" /></el-form-item>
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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  nextProductionNo,
  productionState,
  qualityStatusText,
  receiptStatusOptions,
  receiptStatusText,
  reportQualityOptions,
  statusTag,
  upsertByKey
} from '@/components/knowflow/mock/erpProduction.js'

const route = useRoute()
const router = useRouter()
const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增完工入库单')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  productionOrderNo: '',
  receiptStatus: ''
})

const emptyForm = {
  receiptNo: '',
  productionOrderNo: '',
  sourceReportNo: '',
  productCode: '',
  productName: '',
  lotNo: '',
  completedQty: 0,
  warehouse: '成品仓',
  location: 'FG-A-01',
  qualityResult: 'pending',
  receiptStatus: 'draft',
  receiptDate: '2026-05-04',
  owner: '仓库员-陆晨',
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
  return productionState.receipts.filter(row => {
    const text = [row.receiptNo, row.productionOrderNo, row.productCode, row.productName, row.lotNo].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.productionOrderNo || row.productionOrderNo === filters.productionOrderNo) &&
      (!filters.receiptStatus || row.receiptStatus === filters.receiptStatus)
  })
})

const summaryCards = computed(() => [
  { label: '入库单', value: productionState.receipts.length, hint: '完工入库入口' },
  { label: '待库存联动', value: productionState.receipts.filter(row => row.receiptStatus === 'pending_inventory').length, hint: '等待库存单据承接' },
  { label: '待确认', value: productionState.receipts.filter(row => row.receiptStatus === 'draft').length, hint: '需要仓库确认' },
  { label: '完工数量', value: productionState.receipts.reduce((sum, row) => sum + Number(row.completedQty || 0), 0), hint: '按入库单汇总' }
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
  filters.receiptStatus = ''
}

function openCreateFromQuery() {
  const productionOrderNo = typeof route.query.productionOrderNo === 'string' ? route.query.productionOrderNo : filters.productionOrderNo
  Object.assign(form, cloneRow(emptyForm), { receiptNo: nextProductionNo('FGR'), productionOrderNo: productionOrderNo || '' })
  if (form.productionOrderNo) fillProductionOrder()
  formTitle.value = '新增完工入库单'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.receiptNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  upsertByKey(productionState.receipts, form, 'receiptNo')
  formVisible.value = false
  ElMessage.success('完工入库单已保存')
}

function confirmReceipt(row) {
  if (row.qualityResult === 'failed') {
    row.receiptStatus = 'quality_hold'
    ElMessage.warning('质检不合格，入库单已进入质检冻结。')
    return
  }
  row.receiptStatus = 'pending_inventory'
  ElMessage.success('入库入口已确认，等待库存单据联动。')
}

function fillProductionOrder() {
  const order = productionState.productionOrders.find(row => row.productionOrderNo === form.productionOrderNo)
  if (!order) return
  form.productCode = order.productCode
  form.productName = order.productName
  form.completedQty = order.completedQty || order.plannedQty
  form.lotNo = `LOT-${order.productCode.replace(/^FG-/, '')}-NEW`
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
.handoff-panel,
.filter-panel,
.table-panel,
.summary-grid article {
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);
}

.page-header,
.handoff-panel {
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

.handoff-panel {
  background: #f8fafc;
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
  grid-template-columns: minmax(260px, 1fr) 160px 150px auto;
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
  .page-header,
  .handoff-panel {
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
