<template>
  <section class="quote-page">
    <div class="page-head">
      <div>
        <p class="eyebrow">ERP Sales</p>
        <h1>报价单</h1>
        <p class="subtitle">把 RFQ 识别结果落到可核对、可审批、可导出的报价台账。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="MagicStick" @click="goAiQuote">AI 识别 RFQ</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDrawer">新建报价</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadQuotes">刷新</el-button>
      </div>
    </div>

    <div class="quote-board">
      <main class="list-panel">
        <KfListFilterBar @search="loadQuotes" @reset="resetFilters">
          <el-input
            v-model="filters.keyword"
            :prefix-icon="Search"
            placeholder="搜索报价号、客户或标题"
            clearable
            @keyup.enter="loadQuotes"
            @clear="loadQuotes"
          />
          <el-select v-model="filters.status" clearable placeholder="报价状态">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-checkbox v-model="filters.onlyBlocked" label="只看阻断项" />
          <el-checkbox v-model="filters.onlyPriced" label="已有价格依据" />
        </KfListFilterBar>

        <KfPaginatedTable
          v-loading="loading"
          :data="visibleQuotes"
          class="quote-table"
          row-key="id"
          empty-text="暂无报价单，请新建报价或从 AI RFQ 识别入口生成草稿"
          @row-click="openDetail"
        >
          <el-table-column label="报价单" min-width="210">
            <template #default="{ row }">
              <div class="quote-no">{{ row.quoteNo || `QT-${row.id}` }}</div>
              <div class="quote-title">{{ row.quoteTitle || '未命名报价' }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="customerName" label="客户" min-width="160" />
          <el-table-column label="状态" width="132">
            <template #default="{ row }">
              <el-tag :type="statusMeta(row.quoteStatus).type" effect="light">
                {{ statusMeta(row.quoteStatus).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="132" align="right">
            <template #default="{ row }">{{ money(row.totalAmount, row.currency) }}</template>
          </el-table-column>
          <el-table-column label="毛利" width="96" align="right">
            <template #default="{ row }">{{ percent(row.avgMarginRate) }}</template>
          </el-table-column>
          <el-table-column label="风险" width="150">
            <template #default="{ row }">
              <el-tag :type="riskMeta(row).type" effect="plain">{{ riskMeta(row).label }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="updatedAt" label="更新时间" width="170">
            <template #default="{ row }">{{ shortDate(row.updatedAt || row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="openDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>
      </main>
    </div>

    <el-drawer v-model="detailVisible" class="quote-detail-drawer" size="86%" :with-header="false">
      <div v-if="activeOverview" class="detail-shell">
        <header class="detail-head">
          <div>
            <div class="back-link" @click="detailVisible = false">返回报价列表</div>
            <h2>{{ activeQuote.quoteNo }} {{ activeQuote.quoteTitle }}</h2>
            <div class="detail-meta">
              <span>{{ activeQuote.customerName || '未关联客户' }}</span>
              <span>{{ activeQuote.currency || 'CNY' }}</span>
              <span>税率 {{ percent(activeQuote.taxRate) }}</span>
              <span>有效期 {{ shortDate(activeQuote.validUntil) }}</span>
            </div>
          </div>
          <div class="detail-actions">
            <el-button :icon="Link" @click="goAiQuote">AI 识别 RFQ</el-button>
            <el-button :icon="Connection" :loading="actionLoading" @click="runMatch">匹配商品</el-button>
            <el-button :icon="Coin" :loading="actionLoading" :disabled="hasBlockingUnmatched" @click="runCalculate">
              计算报价
            </el-button>
            <el-dropdown @command="runExport">
              <el-button type="primary" :disabled="exportBlocked">
                导出文件<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="pdf">PDF 报价单</el-dropdown-item>
                  <el-dropdown-item command="xlsx">Excel 明细</el-dropdown-item>
                  <el-dropdown-item command="csv">CSV 明细</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button
              type="success"
              :loading="actionLoading"
              :disabled="acceptBlocked"
              @click="runAccept"
            >
              客户接受
            </el-button>
            <el-button
              v-if="activeQuote.quoteStatus === 'accepted'"
              :loading="actionLoading"
              @click="runCreateSalesOrderDraft"
            >
              进入销售订单
            </el-button>
          </div>
        </header>

        <el-alert
          v-if="hasBlockingUnmatched"
          class="block-alert"
          type="error"
          show-icon
          :closable="false"
          title="存在未匹配商品，已阻断正式报价、计价和导出"
        >
          <template #default>
            请先在“商品匹配”中确认 ERP 商品。未匹配行不会进入正式报价文件。
          </template>
        </el-alert>

        <section class="summary-strip">
          <article>
            <span>报价状态</span>
            <strong>{{ statusMeta(activeQuote.quoteStatus).label }}</strong>
          </article>
          <article :class="{ danger: hasBlockingUnmatched }">
            <span>未匹配商品</span>
            <strong>{{ unmatchedLines.length }}</strong>
          </article>
          <article>
            <span>价格依据</span>
            <strong>{{ priceEvidence.length }}</strong>
          </article>
          <article>
            <span>报价金额</span>
            <strong>{{ money(activeQuote.totalAmount, activeQuote.currency) }}</strong>
          </article>
        </section>

        <el-tabs v-model="activeTab" class="detail-tabs">
          <el-tab-pane label="RFQ 来源" name="rfq">
            <div class="two-col">
              <section class="detail-card">
                <h3>源文件</h3>
                <el-table :data="rfqSources" size="small" empty-text="暂无 RFQ 来源文件">
                  <el-table-column prop="originalName" label="文件名" min-width="180" />
                  <el-table-column prop="sourceType" label="类型" width="90" />
                  <el-table-column prop="parseStatus" label="解析状态" width="110">
                    <template #default="{ row }">
                      <el-tag :type="row.parseStatus === 'parsed' ? 'success' : 'warning'" effect="light">
                        {{ row.parseStatus || 'unknown' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="下载" width="80">
                    <template #default="{ row }">
                      <el-button v-if="row.fileId" link type="primary" @click="downloadFile(row.fileId)">下载</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </section>
              <section class="detail-card">
                <h3>解析复核</h3>
                <div v-if="pendingReviews.length" class="review-list">
                  <article v-for="task in pendingReviews" :key="task.id">
                    <strong>{{ task.title || task.taskType }}</strong>
                    <span>{{ task.reason || '需要人工确认 RFQ 字段' }}</span>
                  </article>
                </div>
                <el-empty v-else description="暂无待复核字段" />
              </section>
            </div>
          </el-tab-pane>

          <el-tab-pane label="报价明细" name="lines">
            <el-table :data="activeOverview.lines || []" row-key="id" class="detail-table">
              <el-table-column prop="lineNo" label="#" width="60" />
              <el-table-column prop="customerItemDesc" label="客户需求" min-width="180" />
              <el-table-column prop="customerPartNo" label="客户料号" width="130" />
              <el-table-column label="ERP 商品" min-width="190">
                <template #default="{ row }">
                  <div :class="['product-cell', { unmatched: isLineUnmatched(row) }]">
                    <strong>{{ row.productCode || '未匹配' }}</strong>
                    <span>{{ row.productName || '需要先匹配商品资料' }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="quantity" label="数量" width="100" align="right" />
              <el-table-column prop="unit" label="单位" width="80" />
              <el-table-column label="成本" width="110" align="right">
                <template #default="{ row }">{{ money(row.costPrice, activeQuote.currency) }}</template>
              </el-table-column>
              <el-table-column label="单价" width="110" align="right">
                <template #default="{ row }">{{ money(row.unitPrice, activeQuote.currency) }}</template>
              </el-table-column>
              <el-table-column label="毛利" width="100" align="right">
                <template #default="{ row }">{{ percent(row.marginRate) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="140">
                <template #default="{ row }">
                  <el-tag :type="lineStatusMeta(row).type" effect="light">{{ lineStatusMeta(row).label }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="商品匹配" name="match">
            <div class="match-grid">
              <article
                v-for="line in activeOverview.lines || []"
                :key="line.id"
                :class="['match-card', { blocked: isLineUnmatched(line) }]"
              >
                <div class="match-card-head">
                  <div>
                    <strong>{{ line.customerItemDesc || `第 ${line.lineNo} 行` }}</strong>
                    <span>{{ line.customerPartNo || '无客户料号' }}</span>
                  </div>
                  <el-tag :type="isLineUnmatched(line) ? 'danger' : 'success'" effect="light">
                    {{ isLineUnmatched(line) ? '阻断' : '已匹配' }}
                  </el-tag>
                </div>
                <div class="selected-product">
                  <span>当前商品</span>
                  <strong>{{ line.productCode || '未匹配商品' }}</strong>
                  <em>{{ line.productName || '请选择候选商品或先维护商品资料' }}</em>
                </div>
                <div class="candidate-list">
                  <button
                    v-for="candidate in candidatesForLine(line.id)"
                    :key="candidate.id"
                    :class="{ selected: candidate.selected }"
                    @click="selectCandidate(line, candidate)"
                  >
                    <strong>{{ candidate.productCode }}</strong>
                    <span>{{ candidate.productName }} / {{ candidate.specModel || '无规格' }}</span>
                    <em>{{ score(candidate.score) }} · {{ candidate.matchReason || candidate.matchSource || '候选匹配' }}</em>
                  </button>
                  <p v-if="!candidatesForLine(line.id).length" class="empty-hint">暂无候选，请先点击“匹配商品”。</p>
                </div>
              </article>
            </div>
          </el-tab-pane>

          <el-tab-pane label="价格依据" name="price">
            <div class="two-col">
              <section class="detail-card">
                <h3>行级价格说明</h3>
                <div class="evidence-list">
                  <article v-for="item in linePriceEvidence" :key="item.id">
                    <div>
                      <strong>{{ item.productCode || item.customerItemDesc || `第 ${item.lineNo} 行` }}</strong>
                      <span>{{ item.pricingExplanation || '暂无定价说明，请先计算报价' }}</span>
                    </div>
                    <em>{{ money(item.costPrice, activeQuote.currency) }} → {{ money(item.unitPrice, activeQuote.currency) }}</em>
                  </article>
                </div>
              </section>
              <section class="detail-card">
                <h3>计算快照与日志</h3>
                <el-timeline>
                  <el-timeline-item
                    v-for="item in priceEvidence"
                    :key="`${item.kind}-${item.id}`"
                    :timestamp="shortDate(item.createdAt)"
                    :type="item.riskLevel === 'high' ? 'danger' : 'primary'"
                  >
                    <strong>{{ item.title }}</strong>
                    <p>{{ item.text }}</p>
                  </el-timeline-item>
                </el-timeline>
                <el-empty v-if="!priceEvidence.length" description="暂无价格依据" />
              </section>
            </div>
          </el-tab-pane>

          <el-tab-pane label="审批与导出" name="approval">
            <div class="two-col">
              <section class="detail-card">
                <h3>审批记录</h3>
                <el-table :data="activeOverview.approvals || []" size="small" empty-text="暂无审批记录">
                  <el-table-column prop="approvalType" label="类型" width="120" />
                  <el-table-column prop="approvalStatus" label="状态" width="120" />
                  <el-table-column prop="reason" label="原因" min-width="180" />
                  <el-table-column prop="approverName" label="审批人" width="120" />
                  <el-table-column prop="approvedAt" label="审批时间" width="160">
                    <template #default="{ row }">{{ shortDate(row.approvedAt || row.updatedAt) }}</template>
                  </el-table-column>
                </el-table>
                <div class="approval-actions">
                  <el-button :loading="actionLoading" :disabled="hasBlockingUnmatched" @click="runSubmitApproval">
                    提交审批
                  </el-button>
                </div>
              </section>
              <section class="detail-card">
                <h3>导出文件</h3>
                <el-table :data="exportFiles" size="small" empty-text="暂无导出文件">
                  <el-table-column prop="originalName" label="文件名" min-width="180" />
                  <el-table-column prop="fileType" label="格式" width="80" />
                  <el-table-column prop="createdAt" label="生成时间" width="160">
                    <template #default="{ row }">{{ shortDate(row.createdAt) }}</template>
                  </el-table-column>
                  <el-table-column label="操作" width="80">
                    <template #default="{ row }">
                      <el-button link type="primary" @click="downloadFile(row.id)">下载</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <el-alert
                  v-if="exportBlocked"
                  class="export-alert"
                  type="warning"
                  :closable="false"
                  show-icon
                  title="导出正式报价前需要完成商品匹配、成本计价和审批"
                />
              </section>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>

    <el-drawer v-model="createVisible" title="新建报价单" size="520px">
      <el-form label-position="top" :model="quoteForm">
        <el-form-item label="报价标题">
          <el-input v-model="quoteForm.quoteTitle" placeholder="例如：华南客户 RFQ 报价" />
        </el-form-item>
        <el-form-item label="客户名称">
          <el-select
            v-model="quoteForm.customerId"
            filterable
            clearable
            placeholder="选择客户后带出报价档案"
            style="width: 100%"
          >
            <el-option
              v-for="customer in customerOptions"
              :key="customer.id"
              :label="`${customer.customerCode || 'CUST'} / ${customer.customerName}`"
              :value="customer.id"
              :disabled="customer.status !== 'active'"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="目标毛利">
          <el-input-number v-model="quoteForm.targetMargin" :min="0" :max="80" :step="1" />
        </el-form-item>
        <el-form-item label="RFQ 文本入口">
          <el-input
            v-model="quoteForm.rfqText"
            type="textarea"
            :rows="5"
            placeholder="可选：粘贴客户询价文本，创建后自动写入报价明细"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="createLoading" @click="createQuoteDraft">创建报价</el-button>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowDown,
  Coin,
  Connection,
  Link,
  MagicStick,
  Plus,
  Refresh,
  Search
} from '@element-plus/icons-vue'
import {
  acceptQuote,
  calculateQuotePrice,
  createSalesOrderDraftFromQuote,
  createQuote,
  exportQuote,
  getQuote,
  getQuoteCustomers,
  downloadQuoteFile,
  getQuotes,
  matchQuoteProducts,
  pasteQuoteRfq,
  selectQuoteMatchCandidate,
  submitQuoteApproval,
  validateQuote
} from '@/api/knowflow/erpQuoteAssistant.js'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const actionLoading = ref(false)
const createLoading = ref(false)
const detailVisible = ref(false)
const createVisible = ref(false)
const activeTab = ref('lines')
const quotes = ref([])
const activeOverview = ref(null)
const openedQueryQuoteId = ref(null)
const customerOptions = ref([])

const filters = reactive({
  keyword: '',
  status: String(route.query.status || 'all'),
  onlyBlocked: false,
  onlyPriced: false
})

const quoteForm = reactive({
  quoteTitle: '',
  customerId: null,
  targetMargin: 18,
  rfqText: ''
})

const statusOptions = [
  { label: '全部', value: 'all' },
  { label: '草稿', value: 'draft' },
  { label: '已解析', value: 'demand_parsed' },
  { label: '已匹配', value: 'product_matched' },
  { label: '已计价', value: 'priced' },
  { label: '待审批', value: 'pending_approval' },
  { label: '已审批', value: 'approved' },
  { label: '已发送', value: 'sent' },
  { label: '已接受', value: 'accepted' }
]

const activeQuote = computed(() => activeOverview.value?.quote || {})
const unmatchedLines = computed(() => (activeOverview.value?.lines || []).filter(isLineUnmatched))
const hasBlockingUnmatched = computed(() => unmatchedLines.value.length > 0)
const pendingReviews = computed(() => (activeOverview.value?.reviewTasks || []).filter(item => item.taskStatus !== 'resolved'))
const rfqSources = computed(() => {
  const sourceDocs = activeOverview.value?.sourceDocuments || []
  if (sourceDocs.length) return sourceDocs
  return (activeOverview.value?.files || []).filter(item => item.filePurpose === 'rfq')
})
const exportFiles = computed(() => (activeOverview.value?.files || []).filter(item => item.filePurpose === 'export' || item.filePurpose === 'quote_output'))
const linePriceEvidence = computed(() => (activeOverview.value?.lines || []).filter(item => item.pricingExplanation || item.unitPrice || item.costPrice))
const priceEvidence = computed(() => [
  ...(activeOverview.value?.priceSnapshots || []).map(item => ({
    id: item.id,
    kind: 'snapshot',
    title: `${item.strategyCode || 'cost_plus'} 价格快照`,
    text: item.priceExplanation || `${money(item.costPrice, activeQuote.value.currency)} -> ${money(item.unitPrice, activeQuote.value.currency)}`,
    riskLevel: item.riskLevel,
    createdAt: item.createdAt
  })),
  ...(activeOverview.value?.priceLogs || []).map(item => ({
    id: item.id,
    kind: 'log',
    title: `${item.strategyCode || 'pricing'} 计算日志`,
    text: item.outputSummary || item.inputSummary || '系统保留了本次报价计算输入与输出',
    riskLevel: item.riskLevel,
    createdAt: item.createdAt
  }))
])
const exportBlocked = computed(() => {
  const status = activeQuote.value.quoteStatus
  return hasBlockingUnmatched.value || !['approved', 'sent', 'accepted'].includes(status)
})
const acceptBlocked = computed(() => {
  const status = activeQuote.value.quoteStatus
  return hasBlockingUnmatched.value || !['approved', 'sent'].includes(status)
})

const visibleQuotes = computed(() => {
  return quotes.value.filter(item => {
    const keyword = filters.keyword.trim().toLowerCase()
    const matchedKeyword = !keyword || [item.quoteNo, item.quoteTitle, item.customerName].some(value => String(value || '').toLowerCase().includes(keyword))
    const matchedStatus = filters.status === 'all' || item.quoteStatus === filters.status
    const blocked = riskMeta(item).blocked
    const priced = Number(item.totalAmount || 0) > 0 || ['priced', 'pending_approval', 'approved', 'sent', 'accepted'].includes(item.quoteStatus)
    return matchedKeyword && matchedStatus && (!filters.onlyBlocked || blocked) && (!filters.onlyPriced || priced)
  })
})

const metrics = computed(() => {
  const blocked = quotes.value.filter(item => riskMeta(item).blocked).length
  const priced = quotes.value.filter(item => Number(item.totalAmount || 0) > 0).length
  const pending = quotes.value.filter(item => item.quoteStatus === 'pending_approval').length
  return [
    { label: '报价总数', value: quotes.value.length, hint: 'ERP 报价台账' },
    { label: '阻断项', value: blocked, hint: '需人工核对' },
    { label: '已有价格依据', value: priced, hint: '可追溯计算' },
    { label: '待审批', value: pending, hint: '低毛利或异常报价' }
  ]
})

onMounted(() => {
  applyRouteIntent()
  loadQuoteCustomers()
  loadQuotes()
})

watch(
  () => route.query,
  () => {
    applyRouteIntent()
    loadQuotes()
  }
)

async function loadQuotes() {
  loading.value = true
  try {
    quotes.value = await getQuotes({
      keyword: filters.keyword || undefined
    })
    const queryQuoteId = Number(route.query.quoteId || 0)
    if (queryQuoteId && openedQueryQuoteId.value !== queryQuoteId) {
      openedQueryQuoteId.value = queryQuoteId
      await openDetail(quotes.value.find(item => item.id === queryQuoteId) || { id: queryQuoteId })
    }
  } catch (error) {
    console.warn('load quotes failed', error)
    ElMessage.error('报价列表加载失败，请确认后端服务和 ERP 数据库')
  } finally {
    loading.value = false
  }
}

async function loadQuoteCustomers() {
  try {
    customerOptions.value = await getQuoteCustomers({})
  } catch (error) {
    console.warn('load quote customers failed', error)
  }
}

function changeStatus(status) {
  filters.status = status
}

function resetFilters() {
  filters.keyword = ''
  filters.status = 'all'
  filters.onlyBlocked = false
  filters.onlyPriced = false
  loadQuotes()
}

function applyRouteIntent() {
  const statusValues = statusOptions.map(item => item.value)
  const queryStatus = String(route.query.status || 'all')
  filters.status = statusValues.includes(queryStatus) ? queryStatus : 'all'
  filters.onlyBlocked = route.query.filter === 'unmatched'
  if (route.query.action === 'new') {
    openCreateDrawer()
  }
}

function countByStatus(status) {
  if (status === 'all') return quotes.value.length
  return quotes.value.filter(item => item.quoteStatus === status).length
}

async function openDetail(row) {
  detailVisible.value = true
  activeTab.value = 'lines'
  actionLoading.value = true
  try {
    activeOverview.value = await getQuote(row.id)
  } catch (error) {
    console.warn('load quote detail failed', error)
    ElMessage.error('报价详情加载失败')
  } finally {
    actionLoading.value = false
  }
}

async function refreshDetail() {
  if (!activeQuote.value.id) return
  activeOverview.value = await getQuote(activeQuote.value.id)
  await loadQuotes()
}

async function runMatch() {
  await runAction(async () => {
    activeOverview.value = await matchQuoteProducts(activeQuote.value.id)
    activeTab.value = 'match'
    ElMessage.success('商品匹配已更新')
  })
}

async function runCalculate() {
  await runAction(async () => {
    activeOverview.value = await calculateQuotePrice({
      quoteId: activeQuote.value.id,
      data: {
        strategy: activeQuote.value.pricingStrategy || 'cost_plus',
        targetMargin: activeQuote.value.targetMargin || 18,
        taxIncluded: activeQuote.value.taxIncluded !== false
      }
    })
    activeTab.value = 'price'
    ElMessage.success('报价已计算，价格依据已写入')
  })
}

async function runSubmitApproval() {
  await runAction(async () => {
    activeOverview.value = await validateQuote(activeQuote.value.id)
    activeOverview.value = await submitQuoteApproval(activeQuote.value.id)
    activeTab.value = 'approval'
    ElMessage.success('已提交审批')
  })
}

async function runExport(format) {
  await runAction(async () => {
    activeOverview.value = await exportQuote({
      quoteId: activeQuote.value.id,
      data: { format, templateCode: 'default' }
    })
    activeTab.value = 'approval'
    ElMessage.success(`已生成 ${String(format).toUpperCase()} 报价文件`)
    await refreshDetail()
  })
}

async function runAccept() {
  await runAction(async () => {
    activeOverview.value = await acceptQuote({
      quoteId: activeQuote.value.id,
      data: {
        acceptedBy: 'customer',
        acceptanceChannel: 'manual',
        operatorName: 'sales'
      }
    })
    activeTab.value = 'approval'
    ElMessage.success('客户接受已记录，并已生成销售订单')
    await refreshDetail()
  })
}

async function runCreateSalesOrderDraft() {
  await runAction(async () => {
    await createSalesOrderDraftFromQuote({
      quoteId: activeQuote.value.id,
      data: { operatorName: 'sales' }
    })
    ElMessage.success('销售订单已生成')
    await refreshDetail()
    router.push({ path: '/knowflow/erp/sales-orders', query: { quoteId: activeQuote.value.id } })
  })
}

async function selectCandidate(line, candidate) {
  await runAction(async () => {
    activeOverview.value = await selectQuoteMatchCandidate({
      quoteId: activeQuote.value.id,
      lineId: line.id,
      candidateId: candidate.id,
      data: { operatorName: 'sales' }
    })
    ElMessage.success('候选商品已应用')
  })
}

async function runAction(task) {
  if (!activeQuote.value.id) return
  actionLoading.value = true
  try {
    await task()
    await loadQuotes()
  } catch (error) {
    console.warn('quote action failed', error)
    ElMessage.error(error?.response?.data?.message || '操作失败，请确认报价状态和数据完整性')
  } finally {
    actionLoading.value = false
  }
}

function openCreateDrawer() {
  quoteForm.quoteTitle = ''
  quoteForm.customerId = route.query.customerId ? Number(route.query.customerId) : null
  quoteForm.targetMargin = 18
  quoteForm.rfqText = ''
  createVisible.value = true
}

async function createQuoteDraft() {
  if (!quoteForm.customerId) {
    ElMessage.warning('请先选择客户，报价单必须关联客户主体')
    return
  }
  createLoading.value = true
  try {
    const customer = customerOptions.value.find(item => item.id === quoteForm.customerId)
    const overview = await createQuote({
      quoteTitle: quoteForm.quoteTitle || `${customer?.customerName || '客户'} RFQ 报价`,
      customerId: quoteForm.customerId,
      targetMargin: quoteForm.targetMargin,
      pricingStrategy: 'cost_plus'
    })
    activeOverview.value = overview
    if (quoteForm.rfqText.trim()) {
      activeOverview.value = await pasteQuoteRfq({ quoteId: overview.quote.id, text: quoteForm.rfqText.trim() })
    }
    createVisible.value = false
    detailVisible.value = true
    activeTab.value = quoteForm.rfqText.trim() ? 'lines' : 'rfq'
    await loadQuotes()
    ElMessage.success('报价草稿已创建')
  } catch (error) {
    console.warn('create quote failed', error)
    ElMessage.error('创建报价失败')
  } finally {
    createLoading.value = false
  }
}

function candidatesForLine(lineId) {
  return (activeOverview.value?.matchCandidates || []).filter(item => item.lineId === lineId)
}

function isLineUnmatched(line) {
  const status = String(line.matchStatus || '').toLowerCase()
  return !line.productId || status === 'unmatched' || status === 'need_product' || String(line.riskFlags || '').includes('UNMATCHED')
}

function statusMeta(status) {
  const map = {
    draft: ['草稿', 'info'],
    rfq_uploaded: ['RFQ 已上传', 'warning'],
    demand_parsed: ['已解析', 'warning'],
    product_matched: ['已匹配', 'primary'],
    priced: ['已计价', 'success'],
    pending_approval: ['待审批', 'warning'],
    approved: ['已审批', 'success'],
    sent: ['已发送', 'primary'],
    accepted: ['已接受', 'success'],
    sales_order_draft: ['已转销售订单', 'success']
  }
  const item = map[status] || [status || '未知', 'info']
  return { label: item[0], type: item[1] }
}

function lineStatusMeta(row) {
  if (isLineUnmatched(row)) return { label: '未匹配阻断', type: 'danger' }
  if (row.lineStatus === 'cost_missing') return { label: '成本缺失', type: 'danger' }
  if (row.lineStatus === 'low_margin') return { label: '低毛利', type: 'warning' }
  if (row.unitPrice) return { label: '可报价', type: 'success' }
  return { label: row.lineStatus || row.matchStatus || '待处理', type: 'info' }
}

function riskMeta(row) {
  const riskText = `${row.riskLevel || ''} ${row.riskSummary || ''}`.toLowerCase()
  const blocked = riskText.includes('unmatched') || riskText.includes('cost_missing') || riskText.includes('high')
  if (blocked) return { label: row.riskSummary || '存在阻断风险', type: 'danger', blocked: true }
  if (row.riskLevel && row.riskLevel !== 'normal') return { label: row.riskSummary || row.riskLevel, type: 'warning', blocked: false }
  return { label: '正常', type: 'success', blocked: false }
}

function money(value, currency = 'CNY') {
  const amount = Number(value || 0)
  if (!amount) return '-'
  return new Intl.NumberFormat('zh-CN', {
    style: 'currency',
    currency: currency || 'CNY',
    maximumFractionDigits: 2
  }).format(amount)
}

function percent(value) {
  if (value === null || value === undefined || value === '') return '-'
  return `${Number(value).toFixed(1)}%`
}

function score(value) {
  if (value === null || value === undefined) return '未知分'
  const normalized = Number(value) <= 1 ? Number(value) * 100 : Number(value)
  return `${normalized.toFixed(0)} 分`
}

function shortDate(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function downloadFile(fileId) {
  await downloadQuoteFile({ quoteId: activeQuote.value.id, fileId })
}

function goAiQuote() {
  router.push('/knowflow/erp-ai/quote')
}
</script>

<style scoped>
.quote-page {
  color: #172033;
}

.page-head {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
  text-transform: uppercase;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 26px;
}

.subtitle {
  margin-top: 8px;
  color: #64748b;
  font-size: 14px;
}

.head-actions,
.detail-actions,
.approval-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.quote-board,
.detail-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.summary-strip span,
.selected-product span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.quote-board {
  display: grid;
  grid-template-columns: 210px minmax(0, 1fr);
  min-height: 520px;
  overflow: hidden;
}

.filter-panel {
  padding: 14px;
  background: #f8fafc;
  border-right: 1px solid #e5e7eb;
}

.filter-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 800;
}

.status-filter {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  min-height: 36px;
  margin-bottom: 4px;
  padding: 0 10px;
  color: #475569;
  background: transparent;
  border: 0;
  border-radius: 8px;
  cursor: pointer;
}

.status-filter.active,
.status-filter:hover {
  color: #0f766e;
  background: #e6fffb;
}

.list-panel {
  min-width: 0;
  padding: 14px;
}

.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.quote-no {
  font-weight: 800;
}

.quote-title,
.detail-meta,
.product-cell span,
.match-card-head span,
.selected-product em {
  color: #64748b;
  font-size: 12px;
}

.quote-table :deep(.el-table__row) {
  cursor: pointer;
}

.detail-shell {
  min-height: 100%;
  padding: 18px;
  background: #f6f8fb;
}

.detail-head {
  display: flex;
  gap: 16px;
  justify-content: space-between;
  margin-bottom: 12px;
}

.back-link {
  margin-bottom: 6px;
  color: #0f766e;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
}

.block-alert,
.export-alert {
  margin-bottom: 12px;
}

.summary-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.summary-strip article {
  padding: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.summary-strip strong {
  display: block;
  margin-top: 6px;
  font-size: 18px;
}

.summary-strip .danger {
  border-color: #fecaca;
  background: #fff7f7;
}

.detail-tabs {
  padding: 14px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.two-col {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(320px, 0.9fr);
  gap: 12px;
}

.detail-card {
  padding: 14px;
}

.detail-card h3 {
  margin-bottom: 12px;
  font-size: 15px;
}

.product-cell {
  display: flex;
  flex-direction: column;
}

.product-cell.unmatched strong {
  color: #dc2626;
}

.match-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.match-card {
  padding: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.match-card.blocked {
  border-color: #fecaca;
  background: #fff7f7;
}

.match-card-head {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.match-card-head strong,
.match-card-head span {
  display: block;
}

.selected-product {
  margin: 12px 0;
  padding: 10px;
  background: #f8fafc;
  border-radius: 8px;
}

.selected-product strong {
  display: block;
  margin: 4px 0;
}

.candidate-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.candidate-list button {
  display: grid;
  gap: 3px;
  width: 100%;
  padding: 9px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.candidate-list button.selected,
.candidate-list button:hover {
  border-color: #0f766e;
  background: #ecfdf5;
}

.candidate-list span,
.candidate-list em,
.empty-hint,
.evidence-list span,
.evidence-list em,
.review-list span {
  color: #64748b;
  font-size: 12px;
  font-style: normal;
}

.evidence-list,
.review-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.evidence-list article,
.review-list article {
  display: flex;
  gap: 10px;
  justify-content: space-between;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.review-list article {
  display: block;
}

.approval-actions {
  margin-top: 12px;
}

@media (max-width: 1100px) {
  .summary-strip,
  .match-grid,
  .two-col {
    grid-template-columns: 1fr;
  }

  .quote-board {
    grid-template-columns: 1fr;
  }

  .filter-panel {
    border-right: 0;
    border-bottom: 1px solid #e5e7eb;
  }

  .detail-head,
  .page-head {
    flex-direction: column;
  }

  .head-actions,
  .detail-actions {
    justify-content: flex-start;
  }
}
</style>
