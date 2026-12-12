<template>
  <section class="rfq-page">
    <KfPageHeader
      eyebrow="ERP Sales"
      title="RFQ 询价"
      description="聚合客户询价来源、AI 识别状态和目标报价，作为销售报价前的需求入口。"
    >
      <el-button :icon="MagicStick" @click="goAiRfq">AI 识别 RFQ</el-button>
      <el-button type="primary" :icon="Plus" @click="createQuote">生成报价</el-button>
      <el-button :icon="Refresh" :loading="loading" @click="loadInquiries">刷新</el-button>
    </KfPageHeader>

    <KfListFilterBar @search="loadInquiries" @reset="resetFilters">
      <el-input
        v-model="filters.keyword"
        class="keyword"
        clearable
        placeholder="搜索 RFQ 编号、客户、来源或报价"
        :prefix-icon="Search"
        @keyup.enter="loadInquiries"
        @clear="loadInquiries"
      />
      <el-select v-model="filters.status" clearable placeholder="识别状态" class="status-select">
        <el-option v-for="item in statusOptions" :key="item" :label="item" :value="item" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <KfPaginatedTable
        v-loading="loading"
        :data="inquiries"
        height="560"
        row-key="id"
        empty-text="暂无 RFQ 询价记录"
        @row-click="openDetail"
      >
        <el-table-column prop="rfqNo" label="RFQ 编号" min-width="160" fixed />
        <el-table-column prop="customerName" label="客户" min-width="170" />
        <el-table-column label="RFQ 来源" min-width="190">
          <template #default="{ row }">
            <div class="source-cell">
              <strong>{{ row.sourceName }}</strong>
              <span>{{ row.sourceType }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="demandLineCount" label="需求行数" width="100" align="right" />
        <el-table-column label="识别状态" width="120">
          <template #default="{ row }">
            <el-tag :type="recognitionMeta(row.recognitionStatus).type" effect="light">
              {{ row.recognitionStatus }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="unmatchedCount" label="未匹配" width="100" align="right">
          <template #default="{ row }">
            <span :class="{ danger: row.unmatchedCount > 0 }">{{ row.unmatchedCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="目标报价" min-width="170">
          <template #default="{ row }">
            <el-button v-if="row.targetQuoteId" link type="primary" @click.stop="openQuote(row)">
              {{ row.targetQuoteNo }}
            </el-button>
            <span v-else>待生成</span>
            <div class="minor">{{ row.quoteStatus }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="aiTaskNo" label="来源 AI 任务" min-width="140" />
        <el-table-column prop="createdAt" label="创建时间" min-width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="View" @click.stop="openDetail(row)">详情</el-button>
            <el-button v-if="row.targetQuoteId" size="small" type="primary" @click.stop="openQuote(row)">报价</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" size="560px" :title="detailTitle" destroy-on-close>
      <template v-if="activeInquiry">
        <section class="detail-section">
          <h3>询价来源</h3>
          <dl>
            <div><dt>客户</dt><dd>{{ activeInquiry.customerName }}</dd></div>
            <div><dt>来源</dt><dd>{{ activeInquiry.sourceName }}</dd></div>
            <div><dt>类型</dt><dd>{{ activeInquiry.sourceType }}</dd></div>
            <div><dt>AI 任务</dt><dd>{{ activeInquiry.aiTaskNo }}</dd></div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>识别结果</h3>
          <div class="status-strip">
            <article>
              <span>识别状态</span>
              <strong>{{ activeInquiry.recognitionStatus }}</strong>
            </article>
            <article>
              <span>需求行数</span>
              <strong>{{ activeInquiry.demandLineCount }}</strong>
            </article>
            <article :class="{ dangerCard: activeInquiry.unmatchedCount > 0 }">
              <span>未匹配商品</span>
              <strong>{{ activeInquiry.unmatchedCount }}</strong>
            </article>
          </div>
        </section>

        <section class="detail-section">
          <h3>目标报价</h3>
          <div class="quote-card">
            <div>
              <strong>{{ activeInquiry.targetQuoteNo || '待生成报价' }}</strong>
              <span>{{ activeInquiry.quoteStatus }}</span>
            </div>
            <el-button v-if="activeInquiry.targetQuoteId" type="primary" @click="openQuote(activeInquiry)">打开报价</el-button>
            <el-button v-else type="primary" @click="createQuote">生成报价</el-button>
          </div>
        </section>

        <section class="detail-section">
          <h3>销售路径</h3>
          <el-steps :active="rfqStep(activeInquiry)" finish-status="success" simple>
            <el-step title="RFQ 来源" />
            <el-step title="AI 识别" />
            <el-step title="报价核对" />
            <el-step title="转销售订单" />
          </el-steps>
        </section>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MagicStick, Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { fetchRfqInquiries } from '@/api/knowflow/erpSalesManagement.js'

const router = useRouter()
const loading = ref(false)
const detailVisible = ref(false)
const inquiries = ref([])
const activeInquiry = ref(null)
const filters = reactive({
  keyword: '',
  status: ''
})

const statusOptions = ['待识别', '待复核', '已识别', '识别异常']
const detailTitle = computed(() => activeInquiry.value?.rfqNo || 'RFQ 询价详情')
const summaryCards = computed(() => {
  const unmatched = inquiries.value.reduce((sum, item) => sum + Number(item.unmatchedCount || 0), 0)
  const quoted = inquiries.value.filter(item => item.targetQuoteId).length
  return [
    { label: 'RFQ 总数', value: inquiries.value.length, hint: '客户询价入口' },
    { label: '已识别', value: inquiries.value.filter(item => item.recognitionStatus === '已识别').length, hint: '可进入报价核对' },
    { label: '未匹配商品', value: unmatched, hint: '需要销售或商品资料复核' },
    { label: '已生成报价', value: quoted, hint: '已关联目标报价单' }
  ]
})

onMounted(loadInquiries)

async function loadInquiries() {
  loading.value = true
  try {
    inquiries.value = await fetchRfqInquiries(filters)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  loadInquiries()
}

function openDetail(row) {
  activeInquiry.value = row
  detailVisible.value = true
}

function openQuote(row) {
  if (!row.targetQuoteId) return
  router.push({ path: '/knowflow/erp/quotes', query: { quoteId: row.targetQuoteId } })
}

function createQuote() {
  router.push({ path: '/knowflow/erp/quotes', query: { action: 'new' } })
}

function goAiRfq() {
  router.push('/knowflow/erp-ai/quote')
}

function recognitionMeta(status) {
  const map = {
    已识别: 'success',
    待复核: 'warning',
    待识别: 'info',
    识别异常: 'danger'
  }
  return { type: map[status] || 'info' }
}

function rfqStep(row) {
  if (row.quoteStatus === '已接受' || row.quoteStatus === '已转销售订单') return 4
  if (row.targetQuoteId) return 3
  if (row.recognitionStatus === '已识别') return 2
  return 1
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}
</script>

<style scoped>
.rfq-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.summary-grid article,
.filter-bar,
.table-panel,
.detail-section {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.summary-grid article {
  padding: 14px;
}

.summary-grid span,
.status-strip span,
.source-cell span,
.minor,
dt,
.quote-card span,
.summary-grid em {
  color: #64748b;
  font-size: 12px;
  font-style: normal;
}

.summary-grid strong {
  display: block;
  margin: 6px 0;
  color: #172033;
  font-size: 22px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 12px;
}

.keyword {
  max-width: 360px;
}

.status-select {
  width: 150px;
}

.table-panel {
  overflow: hidden;
}

.source-cell strong,
.source-cell span {
  display: block;
}

.danger {
  color: #dc2626;
  font-weight: 800;
}

.detail-section {
  margin-bottom: 14px;
  padding: 14px;
}

h3 {
  margin: 0 0 12px;
  color: #172033;
  font-size: 15px;
}

dl {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
}

dd {
  margin: 4px 0 0;
  color: #172033;
  font-weight: 700;
}

.status-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.status-strip article {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.status-strip strong {
  display: block;
  margin-top: 5px;
  font-size: 18px;
}

.dangerCard {
  border-color: #fecaca !important;
  background: #fff7f7 !important;
}

.quote-card {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}

.quote-card strong,
.quote-card span {
  display: block;
}

@media (max-width: 900px) {
  .summary-grid,
  .status-strip,
  dl {
    grid-template-columns: 1fr;
  }

  .filter-bar {
    align-items: stretch;
    flex-direction: column;
  }

  .keyword,
  .status-select {
    width: 100%;
    max-width: none;
  }
}
</style>
