<template>
  <div class="purchase-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 采购管理</span>
        <h1>采购需求</h1>
        <p>承接齐套缺料、手工补货、销售订单和生产订单需求，形成可转采购订单的需求池。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增需求</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索需求单、来源单号、商品、供应商" clearable />
      <el-select v-model="filters.sourceType" placeholder="来源类型" clearable>
        <el-option v-for="item in sourceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.status" placeholder="状态" clearable>
        <el-option v-for="item in requestStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.supplier" placeholder="建议供应商" clearable>
        <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>需求明细</strong>
          <span>缺料行保留可用量、在途量和缺口量，后续可直接衔接采购订单。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="requestNo" label="需求单号" min-width="145" fixed />
        <el-table-column prop="sourceType" label="来源" width="112">
          <template #default="{ row }">
            <el-tag :type="sourceTypeTag(row.sourceType)" effect="light">{{ sourceTypeText(row.sourceType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sourceNo" label="来源单号" min-width="140" />
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品" min-width="160" show-overflow-tooltip />
        <el-table-column prop="requiredQty" label="需求数" width="90" />
        <el-table-column prop="availableQty" label="可用" width="82" />
        <el-table-column prop="onOrderQty" label="在途" width="82" />
        <el-table-column prop="shortageQty" label="缺口" width="82">
          <template #default="{ row }">
            <span class="qty-danger">{{ row.shortageQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="requiredDate" label="需求日期" width="115" />
        <el-table-column prop="suggestedSupplier" label="建议供应商" min-width="135" />
        <el-table-column prop="status" label="状态" width="112">
          <template #default="{ row }">
            <el-tag :type="requestStatusTag(row.status)" effect="light">{{ requestStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="linkedPoNo" label="关联订单" min-width="135" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" :disabled="!!row.linkedPoNo" @click="createOrder(row)">转订单</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="采购需求详情" size="430px">
      <div v-if="currentRow" class="detail-list">
        <article><span>需求单号</span><strong>{{ currentRow.requestNo }}</strong></article>
        <article><span>来源</span><strong>{{ sourceTypeText(currentRow.sourceType) }} / {{ currentRow.sourceNo }}</strong></article>
        <article><span>商品</span><strong>{{ currentRow.itemCode }} {{ currentRow.itemName }}</strong></article>
        <article><span>数量口径</span><strong>需求 {{ currentRow.requiredQty }}，可用 {{ currentRow.availableQty }}，在途 {{ currentRow.onOrderQty }}，缺口 {{ currentRow.shortageQty }}</strong></article>
        <article><span>建议供应商</span><strong>{{ currentRow.suggestedSupplier || '-' }}</strong></article>
        <article><span>关联采购订单</span><strong>{{ currentRow.linkedPoNo || '尚未转单' }}</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="680px">
      <el-form :model="form" label-width="104px">
        <div class="form-grid">
          <el-form-item label="来源类型">
            <el-select v-model="form.sourceType">
              <el-option v-for="item in sourceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源单号">
            <el-input v-model="form.sourceNo" />
          </el-form-item>
          <el-form-item label="商品">
            <el-select v-model="form.itemCode" @change="fillItemFields(form, form.itemCode)">
              <el-option v-for="item in purchaseItems" :key="item.itemCode" :label="`${item.itemCode} ${item.itemName}`" :value="item.itemCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="需求数量">
            <el-input-number v-model="form.requiredQty" :min="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="可用量">
            <el-input-number v-model="form.availableQty" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="在途量">
            <el-input-number v-model="form.onOrderQty" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="缺口量">
            <el-input-number v-model="form.shortageQty" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="需求日期">
            <el-date-picker v-model="form.requiredDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="建议供应商">
            <el-select v-model="form.suggestedSupplier" filterable allow-create>
              <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in requestStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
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
import { Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  fillItemFields,
  nextPurchaseNo,
  purchaseItems,
  purchaseState,
  suppliers,
  upsertByKey
} from '@/components/knowflow/mock/erpPurchase.js'

const router = useRouter()
const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增采购需求')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  sourceType: '',
  status: '',
  supplier: ''
})

const sourceTypeOptions = [
  { label: '缺料', value: 'shortage' },
  { label: '手工', value: 'manual' },
  { label: '销售订单', value: 'sales_order' },
  { label: '生产订单', value: 'production_order' }
]

const requestStatusOptions = [
  { label: '草稿', value: 'draft' },
  { label: '已批准', value: 'approved' },
  { label: '待下单', value: 'pending_order' },
  { label: '已转订单', value: 'ordered' },
  { label: '已取消', value: 'cancelled' }
]

const emptyForm = {
  requestNo: '',
  sourceType: 'shortage',
  sourceNo: '',
  itemCode: 'MAT-ABS-001',
  itemName: 'ABS 原料',
  spec: '阻燃级 / 黑色',
  unit: 'kg',
  requiredQty: 1,
  availableQty: 0,
  onOrderQty: 0,
  shortageQty: 1,
  requiredDate: '2026-05-20',
  suggestedSupplier: '',
  requester: '采购计划员',
  status: 'draft',
  linkedPoNo: '',
  remark: ''
}
const form = reactive({ ...emptyForm })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return purchaseState.requests.filter(row => {
    const text = [row.requestNo, row.sourceNo, row.itemCode, row.itemName, row.suggestedSupplier].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.sourceType || row.sourceType === filters.sourceType) &&
      (!filters.status || row.status === filters.status) &&
      (!filters.supplier || row.suggestedSupplier === filters.supplier)
  })
})

const summaryCards = computed(() => [
  { label: '需求总数', value: purchaseState.requests.length, hint: '当前采购需求池' },
  { label: '缺料来源', value: purchaseState.requests.filter(row => row.sourceType === 'shortage').length, hint: '来自齐套或库存预警' },
  { label: '待下单', value: purchaseState.requests.filter(row => ['approved', 'pending_order'].includes(row.status) && !row.linkedPoNo).length, hint: '可转采购订单' },
  { label: '缺口数量', value: purchaseState.requests.reduce((sum, row) => sum + Number(row.shortageQty || 0), 0), hint: '按当前筛选前数据汇总' }
])

function resetFilters() {
  filters.keyword = ''
  filters.sourceType = ''
  filters.status = ''
  filters.supplier = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { requestNo: nextPurchaseNo('PR') })
  formTitle.value = '新增采购需求'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.requestNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  fillItemFields(form, form.itemCode)
  form.shortageQty = Math.max(Number(form.requiredQty || 0) - Number(form.availableQty || 0) - Number(form.onOrderQty || 0), Number(form.shortageQty || 0))
  upsertByKey(purchaseState.requests, form, 'requestNo')
  formVisible.value = false
  ElMessage.success('采购需求已保存')
}

function createOrder(row) {
  const poNo = nextPurchaseNo('PO')
  purchaseState.orders.unshift({
    poNo,
    supplier: row.suggestedSupplier || suppliers[0],
    requestNo: row.requestNo,
    requiredArrivalDate: row.requiredDate,
    buyer: '采购员-吴越',
    itemCode: row.itemCode,
    itemName: row.itemName,
    spec: row.spec,
    qty: row.shortageQty || row.requiredQty,
    unit: row.unit,
    unitPrice: 0,
    taxRate: 13,
    amount: 0,
    arrivalStatus: 'not_arrived',
    invoiceStatus: 'not_invoiced',
    paymentStatus: 'unpaid',
    inspectionStatus: 'pending',
    payableStatus: 'not_created',
    receiptNo: '',
    invoiceNo: '',
    paymentTerm: '月结30天',
    remark: `由采购需求 ${row.requestNo} 转入。`
  })
  row.status = 'ordered'
  row.linkedPoNo = poNo
  ElMessage.success(`已生成采购订单 ${poNo}`)
  router.push('/knowflow/erp/purchase-orders')
}

function sourceTypeText(value) {
  return sourceTypeOptions.find(item => item.value === value)?.label || value || '-'
}

function requestStatusText(value) {
  return requestStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function sourceTypeTag(value) {
  return {
    shortage: 'danger',
    manual: 'info',
    sales_order: 'warning',
    production_order: 'primary'
  }[value] || 'info'
}

function requestStatusTag(value) {
  return {
    draft: 'info',
    approved: 'success',
    pending_order: 'warning',
    ordered: 'success',
    cancelled: 'info'
  }[value] || 'info'
}
</script>

<style scoped>
.purchase-page {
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
  grid-template-columns: minmax(240px, 1fr) 150px 130px 160px;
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
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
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

  .summary-grid,
  .filter-panel,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
