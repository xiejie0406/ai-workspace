<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>收付款流水</h1>
        <p>集中查看银行回单、收款、付款、匹配单据和差异金额，为核销管理提供来源。</p>
      </div>
      <div class="header-actions">
        <el-button :loading="loading" @click="loadData">刷新流水</el-button>
        <el-button type="primary" @click="runMatch">生成 AI 匹配建议</el-button>
      </div>
    </header>

    <section class="panel">
      <KfListFilterBar @search="loadData" @reset="resetFilters">
        <el-input v-model="filters.keyword" clearable placeholder="搜索流水号 / 往来单位 / 摘要" />
        <el-select v-model="filters.direction" clearable placeholder="方向" @change="loadData">
          <el-option label="收款" value="收款" />
          <el-option label="付款" value="付款" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="状态">
          <el-option label="可核销" value="可核销" />
          <el-option label="需确认" value="需确认" />
          <el-option label="已核销" value="已核销" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable
        :data="filteredRows"
        height="390"
        border
        highlight-current-row
        @current-change="selectedRow = $event"
      >
        <el-table-column prop="cashflowNo" label="流水号" min-width="160" fixed />
        <el-table-column prop="counterparty" label="往来单位" min-width="150" />
        <el-table-column prop="direction" label="方向" width="90" />
        <el-table-column prop="amount" label="金额" width="120" />
        <el-table-column prop="occurredDate" label="发生日期" width="120" />
        <el-table-column prop="summary" label="摘要" min-width="180" show-overflow-tooltip />
        <el-table-column prop="matchedDocumentNo" label="匹配单据" min-width="140" />
        <el-table-column prop="matchConfidence" label="置信度" width="100" />
        <el-table-column prop="differenceAmount" label="差异" width="110" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="动作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <section v-if="matchSuggestions.length" class="panel">
      <div class="section-title">
        <strong>AI 匹配建议</strong>
        <span>建议只作为核销草稿来源，最终确认必须由人工完成。</span>
      </div>
      <el-table :data="matchSuggestions" height="220" border>
        <el-table-column prop="cashflowNo" label="流水号" min-width="160" />
        <el-table-column prop="counterparty" label="往来单位" min-width="140" />
        <el-table-column prop="matchedDocumentNo" label="推荐单据" min-width="150" />
        <el-table-column prop="targetAmount" label="单据金额" width="120" />
        <el-table-column prop="score" label="得分" width="80" />
        <el-table-column prop="confidence" label="置信度" width="100" />
        <el-table-column prop="differenceAmount" label="差异" width="110" />
        <el-table-column prop="suggestion" label="建议" min-width="180" show-overflow-tooltip />
      </el-table>
    </section>

    <el-drawer v-model="drawerVisible" title="流水详情" size="520px">
      <template v-if="selectedRow">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="流水号">{{ selectedRow.cashflowNo }}</el-descriptions-item>
          <el-descriptions-item label="往来单位">{{ selectedRow.counterparty }}</el-descriptions-item>
          <el-descriptions-item label="方向">{{ selectedRow.direction }}</el-descriptions-item>
          <el-descriptions-item label="金额">{{ selectedRow.amount }}</el-descriptions-item>
          <el-descriptions-item label="匹配单据">{{ selectedRow.matchedDocumentNo || '待匹配' }}</el-descriptions-item>
          <el-descriptions-item label="匹配置信度">{{ selectedRow.matchConfidence || '-' }}</el-descriptions-item>
          <el-descriptions-item label="差异金额">{{ selectedRow.differenceAmount || '￥0' }}</el-descriptions-item>
          <el-descriptions-item label="摘要">{{ selectedRow.summary }}</el-descriptions-item>
        </el-descriptions>
        <div class="note-box">
          <strong>核销路径</strong>
          <p>流水先与应收、应付或发票形成匹配建议，再生成核销草稿；财务人员复核后才能确认。</p>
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
import { getFinanceCashflows, getFinanceMatchSuggestions } from '@/api/knowflow/erpFinanceAssistant.js'
import { apiErrorMessage, cashflowFallback, moneyText, parseMoney, statusTag } from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const rows = ref([])
const matchSuggestions = ref([])
const selectedRow = ref(null)
const drawerVisible = ref(false)
const filters = reactive({ keyword: '', direction: '', status: '' })

const filteredRows = computed(() => {
  const keyword = filters.keyword.trim()
  return rows.value.filter(row => {
    const keywordMatched = !keyword || `${row.cashflowNo}${row.counterparty}${row.summary}`.includes(keyword)
    const directionMatched = !filters.direction || row.direction === filters.direction
    const statusMatched = !filters.status || row.status === filters.status
    return keywordMatched && directionMatched && statusMatched
  })
})

const summaryCards = computed(() => {
  const inflow = filteredRows.value.filter(row => row.direction === '收款').reduce((sum, row) => sum + parseMoney(row.amount), 0)
  const outflow = filteredRows.value.filter(row => row.direction === '付款').reduce((sum, row) => sum + parseMoney(row.amount), 0)
  const pending = filteredRows.value.filter(row => !String(row.status).includes('已')).length
  return [
    { label: '收款流水', value: moneyText(inflow), hint: '当前筛选范围' },
    { label: '付款流水', value: moneyText(outflow), hint: '当前筛选范围' },
    { label: '待核销', value: `${pending}`, hint: '需进入核销确认' }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    rows.value = await getFinanceCashflows({ direction: filters.direction })
    selectedRow.value = rows.value[0] || null
  } catch (error) {
    rows.value = cashflowFallback
    selectedRow.value = rows.value[0]
    ElMessage.warning(apiErrorMessage(error, '流水接口不可用，已使用本地验收数据'))
  } finally {
    loading.value = false
  }
}

async function runMatch() {
  try {
    matchSuggestions.value = await getFinanceMatchSuggestions({ direction: filters.direction, scope: 'finance-cashflows' })
    ElMessage.success('AI 匹配建议已生成')
  } catch (error) {
    matchSuggestions.value = filteredRows.value.map((row, index) => ({
      id: index + 1,
      cashflowNo: row.cashflowNo,
      counterparty: row.counterparty,
      matchedDocumentNo: row.matchedDocumentNo || '待人工选择',
      targetAmount: row.amount,
      score: row.matchConfidence ? 90 : 60,
      confidence: row.matchConfidence || '待确认',
      differenceAmount: row.differenceAmount || '￥0',
      suggestion: '接口不可用时保留人工复核入口'
    }))
    ElMessage.warning(apiErrorMessage(error, 'AI 匹配建议生成失败，已保留当前流水摘要'))
  }
}

function openDetail(row) {
  selectedRow.value = row
  drawerVisible.value = true
}

function resetFilters() {
  filters.keyword = ''
  filters.direction = ''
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

.page-header,
.header-actions,
.section-title {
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

.page-header p,
.section-title span {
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

.section-title {
  margin-bottom: 12px;
}

.note-box {
  margin-top: 14px;
  background: #f8fafc;
}

.note-box p {
  margin: 6px 0 0;
  color: #475569;
  line-height: 1.6;
}

@media (max-width: 900px) {
  .page-header,
  .header-actions,
  .section-title,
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
