<template>
  <div class="purchase-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 采购管理</span>
        <h1>到货入库</h1>
        <p>记录采购订单到货、收货仓库、到货数量、合格数量、质检状态和入库状态。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增到货</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索到货单、采购订单、商品、批次" clearable />
      <el-select v-model="filters.supplier" placeholder="供应商" clearable>
        <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
      </el-select>
      <el-select v-model="filters.inspectionStatus" placeholder="质检状态" clearable>
        <el-option v-for="item in inspectionStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.inboundStatus" placeholder="入库状态" clearable>
        <el-option v-for="item in inboundStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>到货单明细</strong>
          <span>合格数量才允许形成正式库存流水；质检暂缓的数量会阻断应付确认。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="receiptNo" label="到货单号" min-width="145" fixed />
        <el-table-column prop="poNo" label="采购订单" min-width="145" />
        <el-table-column prop="supplier" label="供应商" min-width="130" />
        <el-table-column prop="arrivalDate" label="到货日期" width="112" />
        <el-table-column prop="warehouse" label="收货仓库" width="115" />
        <el-table-column prop="location" label="库位" width="96" />
        <el-table-column prop="lotNo" label="批次" min-width="135" />
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品" min-width="155" show-overflow-tooltip />
        <el-table-column prop="arrivedQty" label="到货数" width="88" />
        <el-table-column prop="qualifiedQty" label="合格数" width="88">
          <template #default="{ row }"><span class="qty-ok">{{ row.qualifiedQty }}</span></template>
        </el-table-column>
        <el-table-column prop="rejectedQty" label="不合格" width="88">
          <template #default="{ row }"><span :class="Number(row.rejectedQty || 0) > 0 ? 'qty-danger' : ''">{{ row.rejectedQty }}</span></template>
        </el-table-column>
        <el-table-column prop="inspectionStatus" label="质检" width="104">
          <template #default="{ row }"><el-tag :type="inspectionStatusTag(row.inspectionStatus)" effect="light">{{ inspectionStatusText(row.inspectionStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="inboundStatus" label="入库" width="112">
          <template #default="{ row }"><el-tag :type="inboundStatusTag(row.inboundStatus)" effect="light">{{ inboundStatusText(row.inboundStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" :disabled="row.inspectionStatus === 'passed'" @click="passInspection(row)">质检通过</el-button>
            <el-button link type="success" :disabled="row.inboundStatus === 'putaway'" @click="putaway(row)">确认入库</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="到货入库详情" size="430px">
      <div v-if="currentRow" class="detail-list">
        <article><span>到货单</span><strong>{{ currentRow.receiptNo }}</strong></article>
        <article><span>来源订单</span><strong>{{ currentRow.poNo }} / {{ currentRow.supplier }}</strong></article>
        <article><span>收货位置</span><strong>{{ currentRow.warehouse }} {{ currentRow.location }} / {{ currentRow.lotNo }}</strong></article>
        <article><span>数量</span><strong>到货 {{ currentRow.arrivedQty }}，合格 {{ currentRow.qualifiedQty }}，不合格 {{ currentRow.rejectedQty }}</strong></article>
        <article><span>质检与应付</span><strong>{{ inspectionStatusText(currentRow.inspectionStatus) }} / {{ currentRow.payableHold || '可进入对账' }}</strong></article>
        <article><span>备注</span><strong>{{ currentRow.remark || '-' }}</strong></article>
      </div>
    </el-drawer>

    <el-dialog v-model="formVisible" :title="formTitle" width="720px">
      <el-form :model="form" label-width="112px">
        <div class="form-grid">
          <el-form-item label="采购订单">
            <el-select v-model="form.poNo" filterable allow-create @change="fillFromOrder">
              <el-option v-for="order in purchaseState.orders" :key="order.poNo" :label="`${order.poNo} ${order.supplier}`" :value="order.poNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="form.supplier" filterable allow-create>
              <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
            </el-select>
          </el-form-item>
          <el-form-item label="到货日期">
            <el-date-picker v-model="form.arrivalDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="收货仓库">
            <el-select v-model="form.warehouse">
              <el-option v-for="warehouse in warehouses" :key="warehouse" :label="warehouse" :value="warehouse" />
            </el-select>
          </el-form-item>
          <el-form-item label="库位">
            <el-input v-model="form.location" />
          </el-form-item>
          <el-form-item label="批次">
            <el-input v-model="form.lotNo" />
          </el-form-item>
          <el-form-item label="商品">
            <el-select v-model="form.itemCode" @change="fillItemFields(form, form.itemCode)">
              <el-option v-for="item in purchaseItems" :key="item.itemCode" :label="`${item.itemCode} ${item.itemName}`" :value="item.itemCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="到货数量">
            <el-input-number v-model="form.arrivedQty" :min="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="合格数量">
            <el-input-number v-model="form.qualifiedQty" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="不合格数量">
            <el-input-number v-model="form.rejectedQty" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="质检状态">
            <el-select v-model="form.inspectionStatus">
              <el-option v-for="item in inspectionStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库状态">
            <el-select v-model="form.inboundStatus">
              <el-option v-for="item in inboundStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="应付暂缓">
          <el-input v-model="form.payableHold" placeholder="质检差异、数量差异或票据差异原因" />
        </el-form-item>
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
import { ElMessage } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import {
  cloneRow,
  fillItemFields,
  nextPurchaseNo,
  purchaseItems,
  purchaseState,
  suppliers,
  upsertByKey,
  warehouses
} from '@/components/knowflow/mock/erpPurchase.js'

const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增到货入库')
const currentRow = ref(null)

const filters = reactive({
  keyword: '',
  supplier: '',
  inspectionStatus: '',
  inboundStatus: ''
})

const inspectionStatusOptions = [
  { label: '待检', value: 'pending' },
  { label: '合格', value: 'passed' },
  { label: '待处理', value: 'hold' },
  { label: '免检', value: 'not_required' }
]
const inboundStatusOptions = [
  { label: '已收货', value: 'received' },
  { label: '部分入库', value: 'partial_putaway' },
  { label: '已入库', value: 'putaway' },
  { label: '暂缓入库', value: 'blocked' }
]

const emptyForm = {
  receiptNo: '',
  poNo: '',
  supplier: '华东塑化',
  arrivalDate: '2026-05-04',
  warehouse: '质检暂存仓',
  location: 'QC-01',
  lotNo: '',
  itemCode: 'MAT-ABS-001',
  itemName: 'ABS 原料',
  arrivedQty: 1,
  qualifiedQty: 0,
  rejectedQty: 0,
  inspectionStatus: 'pending',
  inboundStatus: 'received',
  inspector: '',
  payableHold: '',
  remark: ''
}
const form = reactive({ ...emptyForm })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return purchaseState.receipts.filter(row => {
    const text = [row.receiptNo, row.poNo, row.itemCode, row.itemName, row.lotNo, row.supplier].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.supplier || row.supplier === filters.supplier) &&
      (!filters.inspectionStatus || row.inspectionStatus === filters.inspectionStatus) &&
      (!filters.inboundStatus || row.inboundStatus === filters.inboundStatus)
  })
})

const summaryCards = computed(() => [
  { label: '到货单数', value: purchaseState.receipts.length, hint: '采购收货记录' },
  { label: '待质检', value: purchaseState.receipts.filter(row => row.inspectionStatus === 'pending').length, hint: '来料检验入口' },
  { label: '已入库', value: purchaseState.receipts.filter(row => row.inboundStatus === 'putaway').length, hint: '可形成库存流水' },
  { label: '暂缓应付', value: purchaseState.receipts.filter(row => row.payableHold).length, hint: '质量或数量差异' }
])

function resetFilters() {
  filters.keyword = ''
  filters.supplier = ''
  filters.inspectionStatus = ''
  filters.inboundStatus = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { receiptNo: nextPurchaseNo('GR') })
  formTitle.value = '新增到货入库'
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
  fillItemFields(form, form.itemCode)
  upsertByKey(purchaseState.receipts, form, 'receiptNo')
  syncOrderReceipt(form)
  formVisible.value = false
  ElMessage.success('到货入库单已保存')
}

function fillFromOrder(poNo) {
  const order = purchaseState.orders.find(row => row.poNo === poNo)
  if (!order) return
  Object.assign(form, {
    supplier: order.supplier,
    itemCode: order.itemCode,
    itemName: order.itemName,
    arrivedQty: order.qty,
    qualifiedQty: order.inspectionStatus === 'not_required' ? order.qty : 0,
    inspectionStatus: order.inspectionStatus === 'not_required' ? 'passed' : 'pending',
    lotNo: `${order.itemCode}-${new Date().getMonth() + 1}${new Date().getDate()}`
  })
}

function passInspection(row) {
  row.inspectionStatus = 'passed'
  row.qualifiedQty = row.arrivedQty - Number(row.rejectedQty || 0)
  row.payableHold = ''
  syncOrderReceipt(row)
  ElMessage.success('来料检验已标记合格')
}

function putaway(row) {
  if (!['passed', 'not_required'].includes(row.inspectionStatus)) {
    ElMessage.warning('需先完成来料检验，再确认入库')
    return
  }
  row.inboundStatus = 'putaway'
  syncOrderReceipt(row)
  ElMessage.success('已确认入库，后续将生成库存流水')
}

function syncOrderReceipt(receipt) {
  const order = purchaseState.orders.find(row => row.poNo === receipt.poNo)
  if (!order) return
  order.receiptNo = receipt.receiptNo
  order.inspectionStatus = receipt.inspectionStatus
  order.arrivalStatus = receipt.inboundStatus === 'putaway' ? 'completed' : 'partial'
  if (receipt.inboundStatus === 'putaway' && receipt.inspectionStatus === 'passed') {
    order.payableStatus = 'created'
  }
}

function inspectionStatusText(value) {
  return inspectionStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function inboundStatusText(value) {
  return inboundStatusOptions.find(item => item.value === value)?.label || value || '-'
}

function inspectionStatusTag(value) {
  return { pending: 'warning', passed: 'success', hold: 'danger', not_required: 'info' }[value] || 'info'
}

function inboundStatusTag(value) {
  return { received: 'primary', partial_putaway: 'warning', putaway: 'success', blocked: 'danger' }[value] || 'info'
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
