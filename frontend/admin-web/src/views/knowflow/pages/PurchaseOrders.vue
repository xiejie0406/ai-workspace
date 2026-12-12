<template>
  <div class="purchase-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 采购管理</span>
        <h1>采购订单</h1>
        <p>管理供应商、到货日期、商品明细和金额，并跟踪到货、开票、付款三类状态。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增订单</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索订单号、需求单、商品、供应商" clearable />
      <el-select v-model="filters.supplier" placeholder="供应商" clearable>
        <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
      </el-select>
      <el-select v-model="filters.arrivalStatus" placeholder="到货状态" clearable>
        <el-option v-for="item in arrivalStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.invoiceStatus" placeholder="开票状态" clearable>
        <el-option v-for="item in invoiceStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.paymentStatus" placeholder="付款状态" clearable>
        <el-option v-for="item in paymentStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>订单明细</strong>
          <span>订单保留质检、入库、应付字段，后续可衔接“到货入库 -> 来料检验 -> 应付”。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="poNo" label="采购订单号" min-width="150" fixed />
        <el-table-column prop="supplier" label="供应商" min-width="130" />
        <el-table-column prop="requestNo" label="来源需求" min-width="135" />
        <el-table-column prop="requiredArrivalDate" label="要求到货" width="112" />
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品" min-width="160" show-overflow-tooltip />
        <el-table-column prop="qty" label="数量" width="86" />
        <el-table-column prop="unitPrice" label="单价" width="92" />
        <el-table-column prop="taxRate" label="税率" width="76">
          <template #default="{ row }">{{ row.taxRate }}%</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="105">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="arrivalStatus" label="到货" width="104">
          <template #default="{ row }"><el-tag :type="arrivalStatusTag(row.arrivalStatus)" effect="light">{{ arrivalStatusText(row.arrivalStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="invoiceStatus" label="开票" width="104">
          <template #default="{ row }"><el-tag :type="invoiceStatusTag(row.invoiceStatus)" effect="light">{{ invoiceStatusText(row.invoiceStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="paymentStatus" label="付款" width="104">
          <template #default="{ row }"><el-tag :type="paymentStatusTag(row.paymentStatus)" effect="light">{{ paymentStatusText(row.paymentStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="receiptNo" label="到货单" min-width="130" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" :disabled="row.arrivalStatus === 'completed'" @click="createReceipt(row)">到货入库</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="采购订单详情" size="440px">
      <div v-if="currentRow" class="detail-list">
        <article><span>采购订单</span><strong>{{ currentRow.poNo }}</strong></article>
        <article><span>供应商与付款条件</span><strong>{{ currentRow.supplier }} / {{ currentRow.paymentTerm }}</strong></article>
        <article><span>商品明细</span><strong>{{ currentRow.itemCode }} {{ currentRow.itemName }}，{{ currentRow.qty }} {{ currentRow.unit }} x {{ currentRow.unitPrice }}</strong></article>
        <article><span>履约状态</span><strong>到货 {{ arrivalStatusText(currentRow.arrivalStatus) }}，开票 {{ invoiceStatusText(currentRow.invoiceStatus) }}，付款 {{ paymentStatusText(currentRow.paymentStatus) }}</strong></article>
        <article><span>后续字段</span><strong>质检 {{ inspectionStatusText(currentRow.inspectionStatus) }}，应付 {{ payableStatusText(currentRow.payableStatus) }}</strong></article>
        <article><span>关联单据</span><strong>需求 {{ currentRow.requestNo || '-' }}，到货 {{ currentRow.receiptNo || '-' }}，发票 {{ currentRow.invoiceNo || '-' }}</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="720px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="供应商">
            <el-select v-model="form.supplier" filterable allow-create>
              <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源需求">
            <el-input v-model="form.requestNo" />
          </el-form-item>
          <el-form-item label="要求到货">
            <el-date-picker v-model="form.requiredArrivalDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="采购员">
            <el-input v-model="form.buyer" />
          </el-form-item>
          <el-form-item label="商品">
            <el-select v-model="form.itemCode" @change="fillItemFields(form, form.itemCode)">
              <el-option v-for="item in purchaseItems" :key="item.itemCode" :label="`${item.itemCode} ${item.itemName}`" :value="item.itemCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="数量">
            <el-input-number v-model="form.qty" :min="1" controls-position="right" @change="recalcAmount" />
          </el-form-item>
          <el-form-item label="单价">
            <el-input-number v-model="form.unitPrice" :min="0" :precision="2" controls-position="right" @change="recalcAmount" />
          </el-form-item>
          <el-form-item label="税率">
            <el-input-number v-model="form.taxRate" :min="0" :max="100" controls-position="right" />
          </el-form-item>
          <el-form-item label="到货状态">
            <el-select v-model="form.arrivalStatus">
              <el-option v-for="item in arrivalStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="开票状态">
            <el-select v-model="form.invoiceStatus">
              <el-option v-for="item in invoiceStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="付款状态">
            <el-select v-model="form.paymentStatus">
              <el-option v-for="item in paymentStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="应付状态">
            <el-select v-model="form.payableStatus">
              <el-option label="未生成" value="not_created" />
              <el-option label="已生成" value="created" />
              <el-option label="已暂缓" value="blocked" />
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
const formTitle = ref('新增采购订单')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  supplier: '',
  arrivalStatus: '',
  invoiceStatus: '',
  paymentStatus: ''
})

const arrivalStatusOptions = [
  { label: '未到货', value: 'not_arrived' },
  { label: '部分到货', value: 'partial' },
  { label: '已到齐', value: 'completed' }
]
const invoiceStatusOptions = [
  { label: '未开票', value: 'not_invoiced' },
  { label: '部分开票', value: 'partial_invoiced' },
  { label: '已开票', value: 'invoiced' }
]
const paymentStatusOptions = [
  { label: '未付款', value: 'unpaid' },
  { label: '部分付款', value: 'partial_paid' },
  { label: '已付款', value: 'paid' }
]

const emptyForm = {
  poNo: '',
  supplier: '华东塑化',
  requestNo: '',
  requiredArrivalDate: '2026-05-20',
  buyer: '采购员-吴越',
  itemCode: 'MAT-ABS-001',
  itemName: 'ABS 原料',
  spec: '阻燃级 / 黑色',
  qty: 1,
  unit: 'kg',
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
  remark: ''
}
const form = reactive({ ...emptyForm })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return purchaseState.orders.filter(row => {
    const text = [row.poNo, row.requestNo, row.itemCode, row.itemName, row.supplier].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.supplier || row.supplier === filters.supplier) &&
      (!filters.arrivalStatus || row.arrivalStatus === filters.arrivalStatus) &&
      (!filters.invoiceStatus || row.invoiceStatus === filters.invoiceStatus) &&
      (!filters.paymentStatus || row.paymentStatus === filters.paymentStatus)
  })
})

const summaryCards = computed(() => [
  { label: '订单数', value: purchaseState.orders.length, hint: '当前采购订单' },
  { label: '未到货', value: purchaseState.orders.filter(row => row.arrivalStatus === 'not_arrived').length, hint: '需要催交或生成入库' },
  { label: '待开票', value: purchaseState.orders.filter(row => row.invoiceStatus !== 'invoiced').length, hint: '后续进入发票管理' },
  { label: '未付款金额', value: money(purchaseState.orders.filter(row => row.paymentStatus !== 'paid').reduce((sum, row) => sum + Number(row.amount || 0), 0)), hint: '仅前端口径' }
])

function resetFilters() {
  filters.keyword = ''
  filters.supplier = ''
  filters.arrivalStatus = ''
  filters.invoiceStatus = ''
  filters.paymentStatus = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { poNo: nextPurchaseNo('PO') })
  formTitle.value = '新增采购订单'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.poNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  fillItemFields(form, form.itemCode)
  recalcAmount()
  upsertByKey(purchaseState.orders, form, 'poNo')
  formVisible.value = false
  ElMessage.success('采购订单已保存')
}

function createReceipt(row) {
  const receiptNo = nextPurchaseNo('GR')
  purchaseState.receipts.unshift({
    receiptNo,
    poNo: row.poNo,
    supplier: row.supplier,
    arrivalDate: '2026-05-04',
    warehouse: '质检暂存仓',
    location: 'QC-01',
    lotNo: `${row.itemCode}-NEW`,
    itemCode: row.itemCode,
    itemName: row.itemName,
    arrivedQty: row.qty,
    qualifiedQty: 0,
    rejectedQty: 0,
    inspectionStatus: row.inspectionStatus === 'not_required' ? 'passed' : 'pending',
    inboundStatus: 'received',
    inspector: '',
    payableHold: '',
    remark: `由采购订单 ${row.poNo} 生成。`
  })
  row.arrivalStatus = 'partial'
  row.receiptNo = receiptNo
  ElMessage.success(`已生成到货入库单 ${receiptNo}`)
  router.push('/knowflow/erp/purchase-receipts')
}

function recalcAmount() {
  form.amount = Number((Number(form.qty || 0) * Number(form.unitPrice || 0)).toFixed(2))
}

function money(value) {
  return `¥${Number(value || 0).toLocaleString()}`
}

function arrivalStatusText(value) {
  return arrivalStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function invoiceStatusText(value) {
  return invoiceStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function paymentStatusText(value) {
  return paymentStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function inspectionStatusText(value) {
  return {
    pending: '待检',
    passed: '合格',
    hold: '待处理',
    not_required: '免检'
  }[value] || value || '-'
}

function payableStatusText(value) {
  return {
    not_created: '未生成',
    created: '已生成',
    blocked: '已暂缓'
  }[value] || value || '-'
}

function arrivalStatusTag(value) {
  return { not_arrived: 'warning', partial: 'primary', completed: 'success' }[value] || 'info'
}

function invoiceStatusTag(value) {
  return { not_invoiced: 'warning', partial_invoiced: 'primary', invoiced: 'success' }[value] || 'info'
}

function paymentStatusTag(value) {
  return { unpaid: 'warning', partial_paid: 'primary', paid: 'success' }[value] || 'info'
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
  grid-template-columns: minmax(240px, 1fr) 150px 140px 140px 140px;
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
