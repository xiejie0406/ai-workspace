<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>应收账款</h1>
        <p>跟踪客户应收、已收、未收、到期日和账龄风险，支撑催收、开票和核销。</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">刷新应收</el-button>
    </header>

    <section class="panel">
      <KfListFilterBar @search="loadData" @reset="resetFilters">
        <el-input v-model="filters.keyword" clearable placeholder="搜索客户 / 销售订单 / 发票" />
        <el-select v-model="filters.status" clearable placeholder="状态">
          <el-option label="逾期" value="逾期" />
          <el-option label="待开票" value="待开票" />
          <el-option label="部分收款" value="部分收款" />
          <el-option label="已结清" value="已结清" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable
        :data="filteredRows"
        height="430"
        border
        highlight-current-row
        @current-change="selectedRow = $event"
      >
        <el-table-column prop="customerName" label="客户" min-width="150" fixed />
        <el-table-column prop="sourceNo" label="来源销售单" min-width="140" />
        <el-table-column prop="invoiceNo" label="发票" min-width="140" />
        <el-table-column prop="dueDate" label="到期日" width="120" />
        <el-table-column prop="amount" label="应收金额" width="120" />
        <el-table-column prop="receivedAmount" label="已收金额" width="120" />
        <el-table-column prop="unpaidAmount" label="未收金额" width="120" />
        <el-table-column prop="ageDays" label="账龄" width="90" />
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

    <el-drawer v-model="drawerVisible" title="应收详情" size="520px">
      <template v-if="selectedRow">
        <div class="detail-card">
          <strong>{{ selectedRow.customerName }}</strong>
          <el-tag :type="statusTag(selectedRow.status)" effect="light">{{ selectedRow.status }}</el-tag>
          <p>来源单据：{{ selectedRow.sourceNo }} / 发票：{{ selectedRow.invoiceNo }}</p>
        </div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="应收金额">{{ selectedRow.amount }}</el-descriptions-item>
          <el-descriptions-item label="已收金额">{{ selectedRow.receivedAmount }}</el-descriptions-item>
          <el-descriptions-item label="未收金额">{{ selectedRow.unpaidAmount }}</el-descriptions-item>
          <el-descriptions-item label="到期日">{{ selectedRow.dueDate }}</el-descriptions-item>
          <el-descriptions-item label="账龄">{{ selectedRow.ageDays }} 天</el-descriptions-item>
        </el-descriptions>
        <div class="note-box">
          <strong>业务闭环</strong>
          <p>应收从销售订单和销项发票形成，收款流水进入核销管理后由人工确认结清或保留差异原因。</p>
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
import { getFinanceReceivables } from '@/api/knowflow/erpFinanceAssistant.js'
import { apiErrorMessage, moneyText, parseMoney, receivableFallback, statusTag } from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const rows = ref([])
const selectedRow = ref(null)
const drawerVisible = ref(false)
const filters = reactive({ keyword: '', status: '' })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim()
  return rows.value.filter(row => {
    const keywordMatched = !keyword || `${row.customerName}${row.sourceNo}${row.invoiceNo}`.includes(keyword)
    const statusMatched = !filters.status || row.status === filters.status
    return keywordMatched && statusMatched
  })
})

const summaryCards = computed(() => {
  const total = filteredRows.value.reduce((sum, row) => sum + parseMoney(row.unpaidAmount), 0)
  const overdue = filteredRows.value.filter(row => String(row.status).includes('逾期')).length
  const uninvoiced = filteredRows.value.filter(row => String(row.invoiceNo).includes('待')).length
  return [
    { label: '未收余额', value: moneyText(total), hint: '当前筛选范围' },
    { label: '逾期客户', value: `${overdue}`, hint: '需要催收跟进' },
    { label: '待开票', value: `${uninvoiced}`, hint: '影响收款闭环' }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    rows.value = await getFinanceReceivables({ keyword: filters.keyword, status: filters.status })
    selectedRow.value = rows.value[0] || null
  } catch (error) {
    rows.value = receivableFallback
    selectedRow.value = rows.value[0]
    ElMessage.warning(apiErrorMessage(error, '应收接口不可用，已使用本地验收数据'))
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
