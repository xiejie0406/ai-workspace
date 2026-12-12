<template>
  <div class="purchase-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 采购管理</span>
        <h1>供应商价格</h1>
        <p>维护供应商、商品、阶梯数量、采购价、税率和有效期，供采购需求转订单时引用。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增价格</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input v-model="filters.keyword" placeholder="搜索供应商、商品、编码" clearable />
      <el-select v-model="filters.supplier" placeholder="供应商" clearable>
        <el-option v-for="supplier in suppliers" :key="supplier" :label="supplier" :value="supplier" />
      </el-select>
      <el-select v-model="filters.status" placeholder="状态" clearable>
        <el-option label="启用" value="active" />
        <el-option label="停用" value="inactive" />
        <el-option label="过期" value="expired" />
      </el-select>
      <el-select v-model="filters.qualityLevel" placeholder="质量等级" clearable>
        <el-option label="A" value="A" />
        <el-option label="B" value="B" />
        <el-option label="C" value="C" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>价格明细</strong>
          <span>保留最近采购价、交期、最小起订量和质量等级，方便采购员判断供应商选择。</span>
        </div>
      </div>
      <KfPaginatedTable :data="filteredRows" height="540" size="small" border>
        <el-table-column prop="id" label="价格编号" width="105" fixed />
        <el-table-column prop="supplier" label="供应商" min-width="130" />
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品" min-width="160" show-overflow-tooltip />
        <el-table-column prop="tierQty" label="阶梯数量" width="96" />
        <el-table-column prop="purchasePrice" label="采购价" width="96">
          <template #default="{ row }">{{ money(row.purchasePrice) }}</template>
        </el-table-column>
        <el-table-column prop="currency" label="币种" width="76" />
        <el-table-column prop="taxRate" label="税率" width="76">
          <template #default="{ row }">{{ row.taxRate }}%</template>
        </el-table-column>
        <el-table-column prop="effectiveDate" label="生效日期" width="112" />
        <el-table-column prop="expireDate" label="失效日期" width="112" />
        <el-table-column prop="lastPurchasePrice" label="最近采购价" width="112">
          <template #default="{ row }">{{ money(row.lastPurchasePrice) }}</template>
        </el-table-column>
        <el-table-column prop="leadTimeDays" label="交期天数" width="96" />
        <el-table-column prop="minOrderQty" label="起订量" width="86" />
        <el-table-column prop="qualityLevel" label="质量等级" width="96">
          <template #default="{ row }"><el-tag :type="qualityTag(row.qualityLevel)" effect="light">{{ row.qualityLevel }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="88">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 'active' ? 'warning' : 'success'" @click="toggleStatus(row)">
              {{ row.status === 'active' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" title="供应商价格详情" size="420px">
      <div v-if="currentRow" class="detail-list">
        <article><span>供应商</span><strong>{{ currentRow.supplier }}</strong></article>
        <article><span>商品</span><strong>{{ currentRow.itemCode }} {{ currentRow.itemName }}</strong></article>
        <article><span>价格</span><strong>{{ money(currentRow.purchasePrice) }} / {{ currentRow.currency }}，税率 {{ currentRow.taxRate }}%</strong></article>
        <article><span>阶梯与起订</span><strong>阶梯 {{ currentRow.tierQty }}，起订 {{ currentRow.minOrderQty }}</strong></article>
        <article><span>有效期</span><strong>{{ currentRow.effectiveDate }} 至 {{ currentRow.expireDate }}</strong></article>
        <article><span>供货能力</span><strong>交期 {{ currentRow.leadTimeDays }} 天，质量等级 {{ currentRow.qualityLevel }}</strong></article>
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
          <el-form-item label="商品">
            <el-select v-model="form.itemCode" @change="fillItemFields(form, form.itemCode)">
              <el-option v-for="item in purchaseItems" :key="item.itemCode" :label="`${item.itemCode} ${item.itemName}`" :value="item.itemCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="阶梯数量">
            <el-input-number v-model="form.tierQty" :min="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="采购价">
            <el-input-number v-model="form.purchasePrice" :min="0" :precision="2" controls-position="right" />
          </el-form-item>
          <el-form-item label="币种">
            <el-select v-model="form.currency">
              <el-option label="CNY" value="CNY" />
              <el-option label="USD" value="USD" />
            </el-select>
          </el-form-item>
          <el-form-item label="税率">
            <el-input-number v-model="form.taxRate" :min="0" :max="100" controls-position="right" />
          </el-form-item>
          <el-form-item label="生效日期">
            <el-date-picker v-model="form.effectiveDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="失效日期">
            <el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item label="最近采购价">
            <el-input-number v-model="form.lastPurchasePrice" :min="0" :precision="2" controls-position="right" />
          </el-form-item>
          <el-form-item label="交期天数">
            <el-input-number v-model="form.leadTimeDays" :min="0" controls-position="right" />
          </el-form-item>
          <el-form-item label="起订量">
            <el-input-number v-model="form.minOrderQty" :min="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="质量等级">
            <el-select v-model="form.qualityLevel">
              <el-option label="A" value="A" />
              <el-option label="B" value="B" />
              <el-option label="C" value="C" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option label="启用" value="active" />
              <el-option label="停用" value="inactive" />
              <el-option label="过期" value="expired" />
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
  upsertByKey
} from '@/components/knowflow/mock/erpPurchase.js'

const detailVisible = ref(false)
const formVisible = ref(false)
const formTitle = ref('新增供应商价格')
const currentRow = ref(null)
const filters = reactive({ keyword: '', supplier: '', status: '', qualityLevel: '' })

const emptyForm = {
  id: '',
  supplier: '华东塑化',
  itemCode: 'MAT-ABS-001',
  itemName: 'ABS 原料',
  tierQty: 1,
  purchasePrice: 0,
  currency: 'CNY',
  taxRate: 13,
  effectiveDate: '2026-05-04',
  expireDate: '2026-12-31',
  lastPurchasePrice: 0,
  leadTimeDays: 7,
  minOrderQty: 1,
  qualityLevel: 'A',
  status: 'active'
}
const form = reactive({ ...emptyForm })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return purchaseState.prices.filter(row => {
    const text = [row.id, row.supplier, row.itemCode, row.itemName].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!filters.supplier || row.supplier === filters.supplier) &&
      (!filters.status || row.status === filters.status) &&
      (!filters.qualityLevel || row.qualityLevel === filters.qualityLevel)
  })
})

const summaryCards = computed(() => [
  { label: '价格条目', value: purchaseState.prices.length, hint: '供应商报价档案' },
  { label: '启用价格', value: purchaseState.prices.filter(row => row.status === 'active').length, hint: '可被订单引用' },
  { label: '平均交期', value: `${Math.round(purchaseState.prices.reduce((sum, row) => sum + Number(row.leadTimeDays || 0), 0) / purchaseState.prices.length)} 天`, hint: '按当前本地数据' },
  { label: 'A级供应', value: purchaseState.prices.filter(row => row.qualityLevel === 'A').length, hint: '质量等级 A' }
])

function resetFilters() {
  filters.keyword = ''
  filters.supplier = ''
  filters.status = ''
  filters.qualityLevel = ''
}

function openCreate() {
  Object.assign(form, cloneRow(emptyForm), { id: nextPurchaseNo('SP') })
  formTitle.value = '新增供应商价格'
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, cloneRow(row))
  formTitle.value = `编辑 ${row.id}`
  formVisible.value = true
}

function openDetail(row) {
  currentRow.value = row
  detailVisible.value = true
}

function saveRow() {
  fillItemFields(form, form.itemCode)
  upsertByKey(purchaseState.prices, form, 'id')
  formVisible.value = false
  ElMessage.success('供应商价格已保存')
}

function toggleStatus(row) {
  row.status = row.status === 'active' ? 'inactive' : 'active'
  ElMessage.success(row.status === 'active' ? '价格已启用' : '价格已停用')
}

function money(value) {
  return `¥${Number(value || 0).toLocaleString()}`
}

function qualityTag(value) {
  return { A: 'success', B: 'warning', C: 'danger' }[value] || 'info'
}

function statusTag(value) {
  return { active: 'success', inactive: 'info', expired: 'warning' }[value] || 'info'
}

function statusText(value) {
  return { active: '启用', inactive: '停用', expired: '过期' }[value] || value || '-'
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
  grid-template-columns: minmax(240px, 1fr) 150px 120px 120px;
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
