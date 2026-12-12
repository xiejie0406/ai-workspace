<template>
  <div class="finance-module-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>核销管理</h1>
        <p>保留 AI 匹配建议、核销草稿、人工复核、审批确认和审计记录的完整闭环。</p>
      </div>
      <div class="header-actions">
        <el-button :loading="loading" @click="loadData">刷新核销</el-button>
        <el-button @click="runMatch">AI 匹配建议</el-button>
        <el-button type="primary" @click="createDraft">生成核销草稿</el-button>
      </div>
    </header>

    <section class="workbench">
      <main class="panel">
        <div class="section-title">
          <strong>核销记录</strong>
        </div>
        <KfListFilterBar @search="loadData" @reset="resetFilters">
          <el-select v-model="filters.status" clearable placeholder="状态" @change="loadData">
            <el-option label="草稿" value="draft" />
            <el-option label="待复核" value="pending_review" />
            <el-option label="待审批" value="pending_approval" />
            <el-option label="已确认" value="confirmed" />
          </el-select>
        </KfListFilterBar>

        <KfPaginatedTable
          :data="reconciliations"
          height="390"
          border
          highlight-current-row
          @current-change="selectedReconciliation = $event"
        >
          <el-table-column prop="reconciliationNo" label="核销单号" min-width="160" fixed />
          <el-table-column prop="reconciliationType" label="类型" width="110" />
          <el-table-column prop="status" label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="reconciliationTag(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="totalAmount" label="核销金额" width="120" />
          <el-table-column prop="differenceAmount" label="差异" width="110" />
          <el-table-column prop="operatorName" label="经办人" width="110" />
          <el-table-column label="来源流水" min-width="170" show-overflow-tooltip>
            <template #default="{ row }">{{ formatList(row.cashflowNos) }}</template>
          </el-table-column>
          <el-table-column label="动作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
              <el-button link type="warning" :disabled="!canRowAction(row, 'submit')" @click="submitDraft(row)">提交</el-button>
              <el-button link type="success" :disabled="!canRowAction(row, 'confirm')" @click="confirmDraft(row)">确认</el-button>
              <el-button link type="danger" :disabled="!canRowAction(row, 'reject')" @click="rejectDraft(row)">驳回</el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>
      </main>

      <aside class="panel">
        <div class="section-title compact">
          <strong>AI 匹配建议</strong>
          <span>{{ selectedMatchRows.length }} 条已选</span>
        </div>
        <el-table
          :data="matchSuggestions"
          height="390"
          border
          @selection-change="selectedMatchRows = $event"
        >
          <el-table-column type="selection" width="42" />
          <el-table-column prop="cashflowNo" label="流水" min-width="150" />
          <el-table-column prop="matchedDocumentNo" label="推荐单据" min-width="140" />
          <el-table-column prop="confidence" label="置信度" width="90" />
          <el-table-column prop="differenceAmount" label="差异" width="90" />
        </el-table>
        <div class="note-box">
          <strong>人工确认闭环</strong>
          <p>AI 只推荐流水与单据关系；草稿保存、提交、驳回、作废和最终确认都需要人工动作，并写入审计日志。</p>
        </div>
      </aside>
    </section>

    <el-drawer v-model="drawerVisible" title="核销草稿详情" size="720px">
      <template v-if="detail">
        <div class="detail-meta">
          <strong>{{ detail.reconciliationNo }}</strong>
          <el-tag :type="reconciliationTag(detail.status)" effect="light">{{ detail.status }}</el-tag>
          <span>{{ detail.totalAmount }} / 差异 {{ detail.differenceAmount }}</span>
        </div>

        <el-form :model="form" label-position="top">
          <div class="form-grid">
            <el-form-item label="差异金额">
              <el-input v-model="form.differenceAmount" :disabled="!canSaveDetail" />
            </el-form-item>
            <el-form-item label="差异原因">
              <el-input v-model="form.differenceReason" :disabled="!canSaveDetail" />
            </el-form-item>
          </div>
          <el-form-item label="审计说明">
            <el-input v-model="form.auditNote" type="textarea" :autosize="{ minRows: 2, maxRows: 3 }" :disabled="!canSaveDetail" />
          </el-form-item>
        </el-form>

        <div class="section-title">
          <strong>核销明细</strong>
          <el-button size="small" :disabled="!canSaveDetail" @click="addLine">添加来源</el-button>
        </div>
        <el-table :data="form.lines" border>
          <el-table-column label="类型" width="120">
            <template #default="{ row }">
              <el-select v-model="row.lineType" size="small" :disabled="!canSaveDetail">
                <el-option label="流水" value="cashflow" />
                <el-option label="应收" value="receivable" />
                <el-option label="应付" value="payable" />
                <el-option label="发票" value="invoice" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="来源单号" min-width="150">
            <template #default="{ row }">
              <el-input v-model="row.sourceNo" size="small" :disabled="!canSaveDetail" />
            </template>
          </el-table-column>
          <el-table-column prop="sourceName" label="往来单位" min-width="120" />
          <el-table-column label="金额" width="120">
            <template #default="{ row }">
              <el-input v-model="row.amount" size="small" :disabled="!canSaveDetail" />
            </template>
          </el-table-column>
          <el-table-column prop="matchConfidence" label="置信度" width="90" />
          <el-table-column label="备注" min-width="160">
            <template #default="{ row }">
              <el-input v-model="row.note" size="small" :disabled="!canSaveDetail" />
            </template>
          </el-table-column>
          <el-table-column label="动作" width="70">
            <template #default="{ $index }">
              <el-button link type="danger" :disabled="!canSaveDetail" @click="removeLine($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="drawer-actions">
          <el-button :disabled="!canSaveDetail" :loading="saving" @click="saveDraft">保存草稿</el-button>
          <el-button :disabled="!detailActions.includes('submit')" @click="submitDraft(detail)">提交复核</el-button>
          <el-button type="primary" :disabled="!detailActions.includes('confirm')" @click="confirmDraft(detail)">人工确认</el-button>
          <el-button type="danger" plain :disabled="!detailActions.includes('reject')" @click="rejectDraft(detail)">驳回</el-button>
          <el-button plain :disabled="!detailActions.includes('cancel')" @click="cancelDraft(detail)">作废</el-button>
        </div>

        <div class="note-box">
          <strong>审计记录</strong>
          <p>{{ detail.auditNote || '核销草稿等待复核。' }}</p>
          <p v-if="formatList(detail.riskFlags)">风险：{{ formatList(detail.riskFlags) }}</p>
        </div>
        <div class="audit-list">
          <article v-for="item in detail.auditLogs || []" :key="item.id">
            <strong>{{ item.action }} / {{ item.operatorName || '-' }}</strong>
            <small>{{ item.createdAt }} · {{ item.requestId || 'no-request-id' }}</small>
            <p v-if="item.beforeText">前：{{ item.beforeText }}</p>
            <p v-if="item.afterText">后：{{ item.afterText }}</p>
          </article>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelFinanceReconciliation,
  confirmFinanceReconciliation,
  createFinanceReconciliation,
  getFinanceMatchSuggestions,
  getFinanceReconciliationDetail,
  getFinanceReconciliations,
  rejectFinanceReconciliation,
  submitFinanceReconciliation,
  updateFinanceReconciliation
} from '@/api/knowflow/erpFinanceAssistant.js'
import {
  apiErrorMessage,
  formatList,
  reconciliationFallback,
  reconciliationTag
} from '@/views/knowflow/pages/financeShared.js'

const loading = ref(false)
const saving = ref(false)
const reconciliations = ref([])
const matchSuggestions = ref([])
const selectedMatchRows = ref([])
const selectedReconciliation = ref(null)
const detail = ref(null)
const drawerVisible = ref(false)
const deletedLineIds = ref([])
const filters = reactive({ status: '' })
const form = ref({ differenceAmount: '', differenceReason: '', auditNote: '', lines: [] })

const summaryCards = computed(() => {
  const pending = reconciliations.value.filter(row => ['draft', 'pending_review', 'pending_approval'].includes(row.status)).length
  const confirmed = reconciliations.value.filter(row => row.status === 'confirmed').length
  const risks = reconciliations.value.filter(row => (row.riskFlags || []).length).length
  return [
    { label: '待处理草稿', value: `${pending}`, hint: '需人工复核或审批' },
    { label: '已确认核销', value: `${confirmed}`, hint: '已完成闭环' },
    { label: '含风险标记', value: `${risks}`, hint: '需保留差异原因' }
  ]
})

const detailActions = computed(() => detail.value?.availableActions || [])
const canSaveDetail = computed(() => detailActions.value.includes('save'))

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    reconciliations.value = await getFinanceReconciliations({ status: filters.status })
    selectedReconciliation.value = reconciliations.value[0] || null
  } catch (error) {
    reconciliations.value = reconciliationFallback
    selectedReconciliation.value = reconciliations.value[0]
    ElMessage.warning(apiErrorMessage(error, '核销接口不可用，已使用本地验收数据'))
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.status = ''
  loadData()
}

async function runMatch() {
  try {
    matchSuggestions.value = await getFinanceMatchSuggestions({ scope: 'reconciliation' })
    ElMessage.success('AI 匹配建议已生成')
  } catch (error) {
    matchSuggestions.value = reconciliationFallback.flatMap(item => (item.lines || [])
      .filter(line => line.lineType === 'cashflow')
      .map((line, index) => ({
        id: index + 1,
        cashflowNo: line.sourceNo,
        matchedDocumentNo: item.reconciliationNo,
        confidence: line.matchConfidence,
        differenceAmount: line.differenceAmount
      })))
    ElMessage.warning(apiErrorMessage(error, 'AI 匹配建议生成失败，已保留核销摘要'))
  }
}

async function createDraft() {
  const rows = selectedMatchRows.value.length ? selectedMatchRows.value : matchSuggestions.value.slice(0, 2)
  if (!rows.length) {
    ElMessage.warning('请先生成或选择 AI 匹配建议')
    return
  }
  try {
    const draft = await createFinanceReconciliation({
      suggestionIds: rows.map(row => row.id).filter(Boolean),
      cashflowNos: rows.map(row => row.cashflowNo).filter(Boolean),
      operatorName: '财务人员'
    })
    await loadData()
    await openDetail(draft)
    ElMessage.success(`核销草稿 ${draft.reconciliationNo} 已生成`)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销草稿生成失败'))
  }
}

async function openDetail(row) {
  try {
    detail.value = row.reconciliationId ? await getFinanceReconciliationDetail(row.reconciliationId) : row
  } catch (error) {
    detail.value = row
    ElMessage.warning(apiErrorMessage(error, '核销详情读取失败，已显示列表信息'))
  }
  hydrateForm(detail.value)
  drawerVisible.value = true
}

function hydrateForm(source) {
  deletedLineIds.value = []
  form.value = {
    differenceAmount: source?.differenceAmount || '￥0',
    differenceReason: source?.differenceReason || '',
    auditNote: source?.auditNote || '',
    lines: (source?.lines || []).map(line => ({ ...line, action: 'update' }))
  }
}

function addLine() {
  form.value.lines.push({
    id: null,
    action: 'add',
    lineType: 'cashflow',
    sourceNo: '',
    sourceName: '-',
    amount: '￥0',
    matchConfidence: '',
    differenceAmount: '￥0',
    note: '人工补充来源'
  })
}

function removeLine(index) {
  const [removed] = form.value.lines.splice(index, 1)
  if (removed?.id) deletedLineIds.value.push(removed.id)
}

async function saveDraft() {
  if (!detail.value) return
  saving.value = true
  try {
    const lines = [
      ...form.value.lines.map(line => ({
        id: line.id,
        action: line.action || (line.id ? 'update' : 'add'),
        lineType: line.lineType,
        sourceNo: line.sourceNo,
        amount: line.amount,
        matchConfidence: line.matchConfidence,
        differenceAmount: line.differenceAmount,
        note: line.note
      })),
      ...deletedLineIds.value.map(id => ({ id, action: 'delete' }))
    ]
    detail.value = await updateFinanceReconciliation({
      reconciliationId: detail.value.reconciliationId,
      data: {
        differenceAmount: form.value.differenceAmount,
        differenceReason: form.value.differenceReason,
        auditNote: form.value.auditNote,
        lines
      }
    })
    hydrateForm(detail.value)
    await loadData()
    ElMessage.success('核销草稿已保存')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销草稿保存失败'))
  } finally {
    saving.value = false
  }
}

async function submitDraft(row) {
  await changeDraft(row, 'submit')
}

async function confirmDraft(row) {
  const target = row || detail.value
  if (!target) return
  await ElMessageBox.confirm(`确认核销 ${target.reconciliationNo}？确认后会更新应收、应付和流水状态。`, '人工确认核销', {
    type: 'warning',
    confirmButtonText: '确认核销',
    cancelButtonText: '取消'
  })
  try {
    detail.value = await confirmFinanceReconciliation(target.reconciliationId)
    hydrateForm(detail.value)
    await loadData()
    ElMessage.success('核销已人工确认')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销确认失败'))
  }
}

async function rejectDraft(row) {
  const target = row || detail.value
  if (!target) return
  const { value } = await ElMessageBox.prompt('请填写驳回原因，系统会写入审计日志。', `驳回 ${target.reconciliationNo}`, {
    inputValue: '人工复核不通过，需要重新匹配',
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputValidator: value => value?.trim() ? true : '必须填写驳回原因'
  })
  try {
    detail.value = await rejectFinanceReconciliation({ reconciliationId: target.reconciliationId, data: { reason: value } })
    hydrateForm(detail.value)
    await loadData()
    ElMessage.success('核销草稿已驳回')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销草稿驳回失败'))
  }
}

async function cancelDraft(row) {
  const target = row || detail.value
  if (!target) return
  try {
    detail.value = await cancelFinanceReconciliation({ reconciliationId: target.reconciliationId, data: { reason: '人工作废核销草稿' } })
    hydrateForm(detail.value)
    await loadData()
    ElMessage.success('核销草稿已作废')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销草稿作废失败'))
  }
}

async function changeDraft(row, action) {
  const target = row || detail.value || selectedReconciliation.value
  if (!target) return
  try {
    if (action === 'submit') {
      detail.value = await submitFinanceReconciliation(target.reconciliationId)
      hydrateForm(detail.value)
      await loadData()
      ElMessage.success('核销草稿已提交复核')
    }
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销状态更新失败'))
  }
}

function canRowAction(row, action) {
  if (!row) return false
  if (row.availableActions) return row.availableActions.includes(action)
  const map = {
    submit: ['draft', 'rejected'],
    confirm: ['pending_review', 'pending_approval'],
    reject: ['draft', 'pending_review', 'pending_approval'],
    cancel: ['draft', 'pending_review', 'pending_approval']
  }
  return (map[action] || []).includes(row.status)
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
.section-title,
.detail-meta,
.drawer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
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

.summary-grid,
.workbench {
  display: grid;
  gap: 12px;
}

.summary-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.workbench {
  grid-template-columns: minmax(0, 1fr) 420px;
}

.summary-grid article,
.panel,
.note-box,
.audit-list article {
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

.section-title {
  margin-bottom: 12px;
}

.section-title.compact {
  align-items: flex-start;
  flex-direction: column;
}

.detail-meta,
.drawer-actions {
  justify-content: flex-start;
  margin-bottom: 14px;
}

.form-grid {
  display: grid;
  grid-template-columns: 160px minmax(0, 1fr);
  gap: 12px;
}

.note-box {
  margin-top: 14px;
  background: #f8fafc;
}

.note-box p,
.audit-list p {
  margin: 6px 0 0;
  color: #475569;
  line-height: 1.6;
}

.audit-list {
  display: grid;
  gap: 10px;
  margin-top: 14px;
}

.audit-list small {
  display: block;
  margin-top: 4px;
  color: #64748b;
}

@media (max-width: 1120px) {
  .summary-grid,
  .workbench,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .page-header,
  .header-actions {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
