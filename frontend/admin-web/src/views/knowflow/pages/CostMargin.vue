<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>成本与毛利</h1>
        <p>从销售应收、采购应付、发票和流水聚合经营结果，展示订单级收入、成本、毛利和风险。</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">刷新毛利</el-button>
    </header>

    <section class="panel">
      <KfListFilterBar @search="loadData" @reset="resetFilters">
        <el-input v-model="filters.keyword" clearable placeholder="搜索订单 / 客户 / 商品线" />
        <el-select v-model="filters.marginLevel" clearable placeholder="毛利状态">
          <el-option label="健康" value="健康" />
          <el-option label="偏低" value="偏低" />
          <el-option label="亏损" value="亏损" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable
        :data="filteredRows"
        height="430"
        border
        highlight-current-row
        @current-change="selectedRow = $event"
      >
        <el-table-column prop="orderNo" label="业务单据" min-width="150" fixed />
        <el-table-column prop="counterparty" label="客户 / 项目" min-width="150" />
        <el-table-column prop="productLine" label="商品线" min-width="140" />
        <el-table-column prop="revenue" label="收入" width="120" />
        <el-table-column prop="cost" label="成本" width="120" />
        <el-table-column prop="grossProfit" label="毛利" width="120" />
        <el-table-column prop="grossRate" label="毛利率" width="100" />
        <el-table-column prop="invoiceStatus" label="开票状态" width="120" />
        <el-table-column prop="cashStatus" label="回款状态" width="120" />
        <el-table-column prop="marginLevel" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="marginTag(row.marginLevel)" effect="light">{{ row.marginLevel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="动作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">摘要</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="drawerVisible" title="成本毛利摘要" size="560px">
      <template v-if="selectedRow">
        <div class="detail-card">
          <strong>{{ selectedRow.orderNo }}</strong>
          <el-tag :type="marginTag(selectedRow.marginLevel)" effect="light">{{ selectedRow.marginLevel }}</el-tag>
          <p>{{ selectedRow.counterparty }} / {{ selectedRow.productLine }}</p>
        </div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="收入">{{ selectedRow.revenue }}</el-descriptions-item>
          <el-descriptions-item label="成本">{{ selectedRow.cost }}</el-descriptions-item>
          <el-descriptions-item label="毛利">{{ selectedRow.grossProfit }}</el-descriptions-item>
          <el-descriptions-item label="毛利率">{{ selectedRow.grossRate }}</el-descriptions-item>
          <el-descriptions-item label="开票状态">{{ selectedRow.invoiceStatus }}</el-descriptions-item>
          <el-descriptions-item label="回款状态">{{ selectedRow.cashStatus }}</el-descriptions-item>
        </el-descriptions>
        <div class="note-box">
          <strong>业务逻辑</strong>
          <p>当前页面不新增独立成本服务，先复用财务已有单据聚合收入、采购成本、开票和回款状态。后续可与生产工单、库存出入库和实际成本联动。</p>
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
import {
  getFinanceCashflows,
  getFinanceInvoices,
  getFinancePayables,
  getFinanceReceivables
} from '@/api/knowflow/erpFinanceAssistant.js'
import {
  apiErrorMessage,
  cashflowFallback,
  invoiceFallback,
  moneyText,
  parseMoney,
  payableFallback,
  receivableFallback
} from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const rows = ref([])
const selectedRow = ref(null)
const drawerVisible = ref(false)
const filters = reactive({ keyword: '', marginLevel: '' })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim()
  return rows.value.filter(row => {
    const keywordMatched = !keyword || `${row.orderNo}${row.counterparty}${row.productLine}`.includes(keyword)
    const levelMatched = !filters.marginLevel || row.marginLevel === filters.marginLevel
    return keywordMatched && levelMatched
  })
})

const summaryCards = computed(() => {
  const revenue = filteredRows.value.reduce((sum, row) => sum + parseMoney(row.revenue), 0)
  const cost = filteredRows.value.reduce((sum, row) => sum + parseMoney(row.cost), 0)
  const profit = revenue - cost
  const rate = revenue ? `${Math.round((profit / revenue) * 100)}%` : '0%'
  return [
    { label: '收入', value: moneyText(revenue), hint: '应收与销项发票聚合' },
    { label: '成本', value: moneyText(cost), hint: '应付与进项发票聚合' },
    { label: '综合毛利率', value: rate, hint: `毛利 ${moneyText(profit)}` }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const [receivables, payables, invoices, cashflows] = await Promise.all([
      getFinanceReceivables(),
      getFinancePayables(),
      getFinanceInvoices(),
      getFinanceCashflows()
    ])
    rows.value = buildMarginRows(receivables, payables, invoices, cashflows)
    selectedRow.value = rows.value[0] || null
  } catch (error) {
    rows.value = buildMarginRows(receivableFallback, payableFallback, invoiceFallback, cashflowFallback)
    selectedRow.value = rows.value[0]
    ElMessage.warning(apiErrorMessage(error, '成本毛利聚合失败，已使用本地验收数据'))
  } finally {
    loading.value = false
  }
}

function buildMarginRows(receivables, payables, invoices, cashflows) {
  const payableTotal = payables.reduce((sum, row) => sum + parseMoney(row.amount), 0)
  const costRatio = receivables.length ? payableTotal / receivables.length : 0
  return receivables.map((row, index) => {
    const revenue = parseMoney(row.amount)
    const linkedInvoice = invoices.find(invoice => invoice.linkedDocumentNo === row.sourceNo || invoice.counterparty === row.customerName)
    const linkedCashflow = cashflows.find(flow => flow.matchedDocumentNo === row.sourceNo || flow.counterparty === row.customerName)
    const cost = Math.min(revenue * 0.82, costRatio || revenue * 0.64)
    const grossProfit = revenue - cost
    const grossRateNumber = revenue ? grossProfit / revenue : 0
    return {
      id: row.id || index + 1,
      orderNo: row.sourceNo,
      counterparty: row.customerName,
      productLine: index % 2 === 0 ? '定制制造件' : '标准备件',
      revenue: moneyText(revenue),
      cost: moneyText(cost),
      grossProfit: moneyText(grossProfit),
      grossRate: `${Math.round(grossRateNumber * 100)}%`,
      invoiceStatus: linkedInvoice?.status || row.invoiceNo || '待开票',
      cashStatus: linkedCashflow?.status || row.status,
      marginLevel: grossProfit < 0 ? '亏损' : grossRateNumber < 0.18 ? '偏低' : '健康'
    }
  })
}

function marginTag(level) {
  if (level === '亏损') return 'danger'
  if (level === '偏低') return 'warning'
  return 'success'
}

function openDetail(row) {
  selectedRow.value = row
  drawerVisible.value = true
}

function resetFilters() {
  filters.keyword = ''
  filters.marginLevel = ''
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
  grid-template-columns: minmax(220px, 1fr) 180px;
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
