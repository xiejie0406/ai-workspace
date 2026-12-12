<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>发票管理</h1>
        <p>跟踪销项、进项发票与业务单据的关联关系，识别缺票、红冲、作废和付款前风险。</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">刷新发票</el-button>
    </header>

    <section class="panel">
      <KfListFilterBar @search="loadData" @reset="resetFilters">
        <el-input v-model="filters.keyword" clearable placeholder="搜索发票号 / 往来单位 / 关联单据" />
        <el-select v-model="filters.type" clearable placeholder="类型">
          <el-option label="销项" value="销项" />
          <el-option label="进项" value="进项" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="状态" @change="loadData">
          <el-option label="已开票" value="已开票" />
          <el-option label="已收票" value="已收票" />
          <el-option label="待开票" value="待开票" />
          <el-option label="待收票" value="待收票" />
          <el-option label="已红冲" value="已红冲" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable
        :data="filteredRows"
        height="430"
        border
        highlight-current-row
        @current-change="selectedRow = $event"
      >
        <el-table-column prop="invoiceNo" label="发票号" min-width="160" fixed />
        <el-table-column prop="counterparty" label="往来单位" min-width="150" />
        <el-table-column prop="invoiceType" label="类型" width="90" />
        <el-table-column prop="amount" label="金额" width="120" />
        <el-table-column prop="issueDate" label="开票日期" width="120" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="linkedDocumentNo" label="关联单据" min-width="150" />
        <el-table-column prop="riskNote" label="风险说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="动作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="drawerVisible" title="发票详情" size="520px">
      <template v-if="selectedRow">
        <div class="detail-card">
          <strong>{{ selectedRow.invoiceNo }}</strong>
          <el-tag :type="statusTag(selectedRow.status)" effect="light">{{ selectedRow.status }}</el-tag>
          <p>{{ selectedRow.counterparty }} / {{ selectedRow.invoiceType }}</p>
        </div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="发票金额">{{ selectedRow.amount }}</el-descriptions-item>
          <el-descriptions-item label="开票日期">{{ selectedRow.issueDate }}</el-descriptions-item>
          <el-descriptions-item label="关联单据">{{ selectedRow.linkedDocumentNo }}</el-descriptions-item>
          <el-descriptions-item label="风险说明">{{ selectedRow.riskNote }}</el-descriptions-item>
        </el-descriptions>
        <div class="note-box">
          <strong>服务边界</strong>
          <p>当前页面只管理 ERP 内部发票台账、风险和关联关系，不接入外部开票、验票或真实税控服务。</p>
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
import { getFinanceInvoices } from '@/api/knowflow/erpFinanceAssistant.js'
import { apiErrorMessage, invoiceFallback, moneyText, parseMoney, statusTag } from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const rows = ref([])
const selectedRow = ref(null)
const drawerVisible = ref(false)
const filters = reactive({ keyword: '', type: '', status: '' })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim()
  return rows.value.filter(row => {
    const keywordMatched = !keyword || `${row.invoiceNo}${row.counterparty}${row.linkedDocumentNo}`.includes(keyword)
    const typeMatched = !filters.type || row.invoiceType === filters.type
    const statusMatched = !filters.status || row.status === filters.status
    return keywordMatched && typeMatched && statusMatched
  })
})

const summaryCards = computed(() => {
  const sales = filteredRows.value.filter(row => row.invoiceType === '销项').reduce((sum, row) => sum + parseMoney(row.amount), 0)
  const purchase = filteredRows.value.filter(row => row.invoiceType === '进项').reduce((sum, row) => sum + parseMoney(row.amount), 0)
  const risky = filteredRows.value.filter(row => row.riskNote && row.riskNote !== '正常').length
  return [
    { label: '销项发票', value: moneyText(sales), hint: '客户开票金额' },
    { label: '进项发票', value: moneyText(purchase), hint: '供应商收票金额' },
    { label: '风险发票', value: `${risky}`, hint: '需人工处理' }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    rows.value = await getFinanceInvoices({ status: filters.status })
    selectedRow.value = rows.value[0] || null
  } catch (error) {
    rows.value = invoiceFallback
    selectedRow.value = rows.value[0]
    ElMessage.warning(apiErrorMessage(error, '发票接口不可用，已使用本地验收数据'))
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
  filters.type = ''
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
  grid-template-columns: minmax(220px, 1fr) 160px 160px;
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
