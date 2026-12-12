<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>应付账款</h1>
        <p>管理供应商待付、付款条件、到期日、收票状态和付款审批，避免重复付款。</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">刷新应付</el-button>
    </header>

    <section class="panel">
      <KfListFilterBar @search="loadData" @reset="resetFilters">
        <el-input v-model="filters.keyword" clearable placeholder="搜索供应商 / 采购订单 / 发票" />
        <el-select v-model="filters.status" clearable placeholder="状态">
          <el-option label="待审批" value="待审批" />
          <el-option label="待收票" value="待收票" />
          <el-option label="待付款" value="待付款" />
          <el-option label="已付款" value="已付款" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable
        :data="filteredRows"
        height="430"
        border
        highlight-current-row
        @current-change="selectedRow = $event"
      >
        <el-table-column prop="supplierName" label="供应商" min-width="150" fixed />
        <el-table-column prop="sourceNo" label="来源采购单" min-width="140" />
        <el-table-column prop="invoiceNo" label="发票" min-width="140" />
        <el-table-column prop="dueDate" label="计划付款" width="120" />
        <el-table-column prop="amount" label="应付金额" width="120" />
        <el-table-column prop="paidAmount" label="已付金额" width="120" />
        <el-table-column prop="unpaidAmount" label="待付金额" width="120" />
        <el-table-column prop="paymentTerm" label="付款条件" min-width="120" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="动作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="drawerVisible" title="应付详情" size="520px">
      <template v-if="selectedRow">
        <div class="detail-card">
          <strong>{{ selectedRow.supplierName }}</strong>
          <el-tag :type="statusTag(selectedRow.status)" effect="light">{{ selectedRow.status }}</el-tag>
          <p>来源单据：{{ selectedRow.sourceNo }} / 发票：{{ selectedRow.invoiceNo }}</p>
        </div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="应付金额">{{ selectedRow.amount }}</el-descriptions-item>
          <el-descriptions-item label="已付金额">{{ selectedRow.paidAmount }}</el-descriptions-item>
          <el-descriptions-item label="待付金额">{{ selectedRow.unpaidAmount }}</el-descriptions-item>
          <el-descriptions-item label="付款条件">{{ selectedRow.paymentTerm }}</el-descriptions-item>
          <el-descriptions-item label="计划付款">{{ selectedRow.dueDate }}</el-descriptions-item>
        </el-descriptions>
        <div class="note-box">
          <strong>付款边界</strong>
          <p>页面只登记应付和审批状态，不触发真实支付。付款流水进入核销管理后仍需人工确认。</p>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getFinancePayables } from '@/api/knowflow/erpFinanceAssistant.js'
import { apiErrorMessage, moneyText, parseMoney, payableFallback, statusTag } from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const rows = ref([])
const selectedRow = ref(null)
const drawerVisible = ref(false)
const filters = reactive({ keyword: '', status: '' })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim()
  return rows.value.filter(row => {
    const keywordMatched = !keyword || `${row.supplierName}${row.sourceNo}${row.invoiceNo}`.includes(keyword)
    const statusMatched = !filters.status || row.status === filters.status
    return keywordMatched && statusMatched
  })
})

const summaryCards = computed(() => {
  const total = filteredRows.value.reduce((sum, row) => sum + parseMoney(row.unpaidAmount), 0)
  const approvals = filteredRows.value.filter(row => String(row.status).includes('审批')).length
  const missingInvoices = filteredRows.value.filter(row => String(row.invoiceNo).includes('待')).length
  return [
    { label: '待付余额', value: moneyText(total), hint: '当前筛选范围' },
    { label: '待审批', value: `${approvals}`, hint: '付款前置控制' },
    { label: '待收票', value: `${missingInvoices}`, hint: '采购闭环缺口' }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    rows.value = await getFinancePayables({ keyword: filters.keyword, status: filters.status })
    selectedRow.value = rows.value[0] || null
  } catch (error) {
    rows.value = payableFallback
    selectedRow.value = rows.value[0]
    ElMessage.warning(apiErrorMessage(error, '应付接口不可用，已使用本地验收数据'))
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  selectedRow.value = row
  drawerVisible.value = true
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  loadData()
}
</script>

<style scoped>
.finance-module-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}

.page-header h1 {
  margin: 4px 0 6px;
  color: #0f172a;
  font-size: 26px;
}

.page-header p {
  margin: 0;
  color: #64748b;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.summary-grid article,
.panel,
.detail-card,
.note-box {
  padding: 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.summary-grid span,
.summary-grid small {
  display: block;
  color: #64748b;
}

.summary-grid strong {
  display: block;
  margin: 8px 0;
  color: #0f172a;
  font-size: 24px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 180px 90px;
  gap: 10px;
  margin-bottom: 12px;
}

.detail-card {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.detail-card p,
.note-box p {
  flex-basis: 100%;
  margin: 4px 0 0;
  color: #475569;
  line-height: 1.6;
}

.note-box {
  margin-top: 14px;
  background: #f8fafc;
}

@media (max-width: 900px) {
  .page-header,
  .filters {
    align-items: flex-start;
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
