<template>
  <div class="purchase-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 采购管理</span>
        <h1>采购对账</h1>
        <p>围绕采购订单、入库单和发票核对金额差异，先形成轻量应付入口，不接复杂财务后端。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增对账</el-button>
      </div>
    </header>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.hint }}</small>
      </article>
    </section>

    <section class="filter-panel">
      <el-input v-model="filters.keyword" placeholder="搜索对账单、供应商、订单、入库单、发票" clearable />
      <el-select v-model="filters.supplier" placeholder="供应商" clearable>
        <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
      </el-select>
      <el-select v-model="filters.writeOffStatus" placeholder="核销状态" clearable>
        <el-option v-for="item in writeOffStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.payableStatus" placeholder="应付状态" clearable>
        <el-option v-for="item in payableStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>对账明细</strong>
          <span>差异金额不为 0 或质检暂缓时，应付状态保持暂缓，由财务人工确认。</span>
        </div>
      </div>
      <el-table :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="reconciliationNo" label="对账单号" min-width="150" fixed />
        <el-table-column prop="supplier" label="供应商" min-width="130" />
        <el-table-column prop="poNo" label="采购订单" min-width="140" />
        <el-table-column prop="receiptNo" label="入库单" min-width="140" />
        <el-table-column prop="invoiceNo" label="发票" min-width="140" />
        <el-table-column prop="payableAmount" label="应付金额" width="110">
          <template #default="{ row }">{{ money(row.payableAmount) }}</template>
        </el-table-column>
        <el-table-column prop="invoiceAmount" label="发票金额" width="110">
          <template #default="{ row }">{{ money(row.invoiceAmount) }}</template>
        </el-table-column>
        <el-table-column prop="differenceAmount" label="差异金额" width="110">
          <template #default="{ row }">
            <span :class="Number(row.differenceAmount || 0) ? 'qty-danger' : 'qty-ok'">{{ money(row.differenceAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="writeOffStatus" label="核销" width="106">
          <template #default="{ row }"><el-tag :type="writeOffStatusTag(row.writeOffStatus)" effect="light">{{ writeOffStatusText(row.writeOffStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="payableStatus" label="应付" width="106">
          <template #default="{ row }"><el-tag :type="payableStatusTag(row.payableStatus)" effect="light">{{ payableStatusText(row.payableStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="paymentPlanDate" label="计划付款" width="112" />
        <el-table-column prop="owner" label="负责人" width="120" />
        <el-table-column prop="status" label="状态" width="96">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="success" :disabled="row.status === 'confirmed'" @click="confirm(row)">确认对账</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-drawer v-model="detailVisible" title="采购对账详情" size="440px">
      <div v-if="currentRow" class="detail-list">
        <article><span>对账单</span><strong>{{ currentRow.reconciliationNo }}</strong></article>
        <article><span>三单匹配</span><strong>订单 {{ currentRow.poNo }}，入库 {{ currentRow.receiptNo }}，发票 {{ currentRow.invoiceNo || '未登记' }}</strong></article>
        <article><span>金额</span><strong>应付 {{ money(currentRow.payableAmount) }}，发票 {{ money(currentRow.invoiceAmount) }}，差异 {{ money(currentRow.differenceAmount) }}</strong></article>
        <article><span>状态</span><strong>核销 {{ writeOffStatusText(currentRow.writeOffStatus) }}，应付 {{ payableStatusText(currentRow.payableStatus) }}</strong></article>
        <article><span>计划付款</span><strong>{{ currentRow.paymentPlanDate || '-' }}</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="700px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="供应商">
            <el-select v-model="form.supplier" filterable allow-create>
              <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
            </el-select>
          </el-form-item>
          <el-form-item label="采购订单">
            <el-select v-model="form.poNo" filterable allow-create @change="fillFromOrder">
              <el-option v-for="order in purchaseState.orders" :key="order.poNo" :label="`${order.poNo} ${order.supplier}`" :value="order.poNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库单">
            <el-select v-model="form.receiptNo" filterable allow-create @change="fillFromReceipt">
              <el-option v-for="receipt in purchaseState.receipts" :key="receipt.receiptNo" :label="`${receipt.receiptNo} ${receipt.supplier}`" :value="receipt.receiptNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="发票号">
            <el-input v-model="form.invoiceNo" />
          </el-form-item>
          <el-form-item label="应付金额">
            <el-input-number v-model="form.payableAmount" :min="0" :precision="2" controls-position="right" @change="recalcDifference" />
          </el-form-item>
          <el-form-item label="发票金额">
            <el-input-number v-model="form.invoiceAmount" :min="0" :precision="2" controls-position="right" @change="recalcDifference" />
          </el-form-item>
          <el-form-item label="差异金额">
            <el-input-number v-model="form.differenceAmount" :precision="2" controls-position="right" />
          </el-form-item>
          <el-form-item label="核销状态">
            <el-select v-model="form.writeOffStatus">
              <el-option v-for="item in writeOffStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="应付状态">
            <el-select v-model="form.payableStatus">
              <el-option v-for="item in payableStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="计划付款">
            <el-date-picker v-model="form.paymentPlanDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="负责人">
            <el-input v-model="form.owner" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option label="核对中" value="checking" />
              <el-option label="已确认" value="confirmed" />
              <el-option label="有差异" value="exception" />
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
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  nextPurchaseNo,
  purchaseState,
  suppliers,
  upsertByKey
} from '@/components/knowflow/mock/erpPurchase.js'

const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增采购对账')
const currentRow = ref(null)
const filters = reactive({ keyword: '', supplier: '', writeOffStatus: '', payableStatus: '' })

const writeOffStatusOptions = [
  { label: '待核对', value: 'pending' },
  { label: '已匹配', value: 'matched' },
  { label: '有差异', value: 'exception' }
]
const payableStatusOptions = [
  { label: '未生成', value: 'not_created' },
  { label: '已生成', value: 'created' },
  { label: '已暂缓', value: 'blocked' }
]

const emptyForm = {
  reconciliationNo: '',
  supplier: '华东塑化',
  poNo: '',
  receiptNo: '',
  invoiceNo: '',
  payableAmount: 0,
  invoiceAmount: 0,
  differenceAmount: 0,
  writeOffStatus: 'pending',
  payableStatus: 'not_created',
  paymentPlanDate: '2026-06-15',
  owner: '财务-沈琳',
  status: 'checking',
  remark: ''
}
const form = reactive({ ...emptyForm })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return purchaseState.reconciliations.filter(row => {
    const text = [row.reconciliationNo, row.supplier, row.poNo, row.receiptNo, row.invoiceNo].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.supplier || row.supplier === filters.supplier) &&
      (!filters.writeOffStatus || row.writeOffStatus === filters.writeOffStatus) &&
      (!filters.payableStatus || row.payableStatus === filters.payableStatus)
  })
})

const summaryCards = computed(() => [
  { label: '对账单数', value: purchaseState.reconciliations.length, hint: '采购结算入口' },
  { label: '待核对', value: purchaseState.reconciliations.filter(row => row.writeOffStatus === 'pending').length, hint: '需要财务确认' },
  { label: '差异金额', value: money(purchaseState.reconciliations.reduce((sum, row) => sum + Math.abs(Number(row.differenceAmount || 0)), 0)), hint: '绝对值汇总' },
  { label: '应付金额', value: money(purchaseState.reconciliations.reduce((sum, row) => sum + Number(row.payableAmount || 0), 0)), hint: '可形成应付口径' }
])

function resetFilters() {
  filters.keyword = ''
  filters.supplier = ''
  filters.writeOffStatus = ''
  filters.payableStatus = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { reconciliationNo: nextPurchaseNo('REC') })
  formTitle.value = '新增采购对账'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.reconciliationNo}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  recalcDifference()
  upsertByKey(purchaseState.reconciliations, form, 'reconciliationNo')
  formVisible.value = false
  ElMessage.success('采购对账单已保存')
}

function fillFromOrder(poNo) {
  const order = purchaseState.orders.find(row => row.poNo === poNo)
  if (!order) return
  Object.assign(form, {
    supplier: order.supplier,
    receiptNo: order.receiptNo,
    invoiceNo: order.invoiceNo,
    payableAmount: order.amount * (1 + Number(order.taxRate || 0) / 100),
    invoiceAmount: order.invoiceNo ? order.amount * (1 + Number(order.taxRate || 0) / 100) : 0
  })
  recalcDifference()
}

function fillFromReceipt(receiptNo) {
  const receipt = purchaseState.receipts.find(row => row.receiptNo === receiptNo)
  if (!receipt) return
  form.supplier = receipt.supplier
  form.poNo = receipt.poNo
  const order = purchaseState.orders.find(row => row.poNo === receipt.poNo)
  if (order) {
    const unitAmount = Number(order.unitPrice || 0) * Number(receipt.qualifiedQty || 0)
    form.payableAmount = Number((unitAmount * (1 + Number(order.taxRate || 0) / 100)).toFixed(2))
    form.invoiceAmount = order.invoiceNo ? form.payableAmount : 0
    form.invoiceNo = order.invoiceNo || ''
  }
  if (receipt.payableHold) {
    form.payableStatus = 'blocked'
    form.remark = receipt.payableHold
  }
  recalcDifference()
}

function confirm(row) {
  if (Number(row.differenceAmount || 0) !== 0) {
    row.status = 'exception'
    row.writeOffStatus = 'exception'
    row.payableStatus = 'blocked'
    ElMessage.warning('存在差异，已转为异常对账')
    return
  }
  row.status = 'confirmed'
  row.writeOffStatus = 'matched'
  row.payableStatus = 'created'
  ElMessage.success('对账已确认，已形成应付入口')
}

function recalcDifference() {
  form.differenceAmount = Number((Number(form.payableAmount || 0) - Number(form.invoiceAmount || 0)).toFixed(2))
}

function money(value) {
  return `¥${Number(value || 0).toLocaleString()}`
}

function writeOffStatusText(value) {
  return writeOffStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function payableStatusText(value) {
  return payableStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function statusText(value) {
  return { checking: '核对中', confirmed: '已确认', exception: '有差异' }[value] || value || '-'
}

function writeOffStatusTag(value) {
  return { pending: 'warning', matched: 'success', exception: 'danger' }[value] || 'info'
}

function payableStatusTag(value) {
  return { not_created: 'info', created: 'success', blocked: 'danger' }[value] || 'info'
}

function statusTag(value) {
  return { checking: 'warning', confirmed: 'success', exception: 'danger' }[value] || 'info'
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
  grid-template-columns: minmax(240px, 1fr) 150px 140px 140px;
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

.qty-ok {
  color: #047857;
  font-weight: 800;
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
