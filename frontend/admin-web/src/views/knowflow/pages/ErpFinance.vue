<template>
  <div class="finance-page">
    <input
      ref="financeFileInputRef"
      class="hidden-file-input"
      type="file"
      accept=".xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png"
      @change="handleFinanceFileChange"
    />
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 财务管理</span>
        <h1>应收应付与核销工作台</h1>
        <p>围绕收款、付款、核销、发票和账龄风险，把财务待办沉淀成可确认、可审计的处理闭环。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="DataAnalysis" @click="loadData">刷新数据</el-button>
        <el-button type="primary" :icon="Money" @click="router.push('/knowflow/erp-ai/finance')">进入 AI 财务助手</el-button>
      </div>
    </header>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.hint }}</small>
      </article>
    </section>

    <section class="stage-switch">
      <button
        v-for="stage in stageOptions"
        :key="stage.key"
        :class="{ active: activeStage === stage.key }"
        @click="activeStage = stage.key"
      >
        <span>{{ stage.no }}</span>
        <strong>{{ stage.title }}</strong>
        <small>{{ stage.hint }}</small>
      </button>
    </section>

    <section class="finance-layout">
      <main class="main-panel">
        <div class="panel-title">
          <div>
            <strong>{{ activeStageMeta.title }}</strong>
            <span>{{ activeStageMeta.description }}</span>
          </div>
          <div class="panel-actions">
            <el-button v-if="activeStage === 'match'" plain @click="runMatch">智能匹配</el-button>
            <el-button v-if="activeStage === 'match'" type="primary" @click="createReconciliation">生成核销草稿</el-button>
            <el-button v-if="activeStage === 'reconcile'" plain @click="loadReconciliations">刷新草稿</el-button>
            <el-button
              v-if="activeStage === 'reconcile'"
              type="primary"
              :disabled="!canRowAction(selectedReconciliation, 'confirm')"
              @click="confirmSelectedReconciliation"
            >
              确认核销
            </el-button>
            <el-button v-if="activeStage === 'import'" plain @click="loadPhase4Data">刷新批次</el-button>
            <el-button v-if="activeStage === 'import'" type="primary" @click="triggerFinanceUpload">上传试点文件</el-button>
            <el-button v-if="activeStage === 'rules'" plain @click="previewCurrentRule">预览规则</el-button>
            <el-button v-if="activeStage === 'reports'" type="primary" @click="createTrialReport('collection')">生成催收清单</el-button>
          </div>
        </div>

        <el-table v-if="activeStage === 'receivable'" :data="receivables" height="430" size="small" border>
          <el-table-column prop="customerName" label="客户" min-width="130" fixed />
          <el-table-column prop="sourceNo" label="来源单据" min-width="140" />
          <el-table-column prop="invoiceNo" label="发票" min-width="130" />
          <el-table-column prop="dueDate" label="到期日" width="110" />
          <el-table-column prop="amount" label="应收金额" width="110" />
          <el-table-column prop="unpaidAmount" label="未收金额" width="110" />
          <el-table-column prop="ageDays" label="账龄" width="80" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>

        <el-table v-else-if="activeStage === 'payable'" :data="payables" height="430" size="small" border>
          <el-table-column prop="supplierName" label="供应商" min-width="140" fixed />
          <el-table-column prop="sourceNo" label="采购单" min-width="130" />
          <el-table-column prop="invoiceNo" label="发票" min-width="130" />
          <el-table-column prop="dueDate" label="计划付款" width="110" />
          <el-table-column prop="amount" label="应付金额" width="110" />
          <el-table-column prop="unpaidAmount" label="待付金额" width="110" />
          <el-table-column prop="paymentTerm" label="付款条件" min-width="110" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>

        <el-table
          v-else-if="activeStage === 'match'"
          :data="matchRows"
          height="430"
          size="small"
          border
          @selection-change="selectedMatchRows = $event"
        >
          <el-table-column type="selection" width="42" />
          <el-table-column prop="cashflowNo" label="流水号" min-width="150" fixed />
          <el-table-column prop="counterparty" label="往来单位" min-width="130" />
          <el-table-column prop="direction" label="方向" width="80" />
          <el-table-column prop="amount" label="金额" width="110" />
          <el-table-column prop="matchedDocumentNo" label="推荐单据" min-width="150" />
          <el-table-column prop="targetAmount" label="单据金额" width="110" />
          <el-table-column prop="score" label="得分" width="70" />
          <el-table-column prop="confidence" label="置信度" width="90" />
          <el-table-column prop="differenceAmount" label="差异" width="90" />
          <el-table-column label="风险" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              {{ formatList(row.riskFlags) || '无' }}
            </template>
          </el-table-column>
          <el-table-column label="匹配原因" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">
              {{ formatList(row.matchReasons) || '待生成解释' }}
            </template>
          </el-table-column>
          <el-table-column prop="suggestion" label="建议" min-width="160" show-overflow-tooltip />
        </el-table>

        <el-table
          v-else-if="activeStage === 'reconcile'"
          :data="reconciliations"
          height="430"
          size="small"
          border
          highlight-current-row
          @current-change="handleReconciliationCurrentChange"
        >
          <el-table-column prop="reconciliationNo" label="核销单号" min-width="160" fixed />
          <el-table-column prop="reconciliationType" label="类型" width="90" />
          <el-table-column prop="status" label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="reconciliationTag(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="totalAmount" label="核销金额" width="110" />
          <el-table-column prop="differenceAmount" label="差异" width="100" />
          <el-table-column prop="operatorName" label="经办人" width="100" />
          <el-table-column label="来源流水" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ formatList(row.cashflowNos) }}
            </template>
          </el-table-column>
          <el-table-column label="动作" width="280" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openReconciliation(row)">详情</el-button>
              <el-button link type="warning" :disabled="!canRowAction(row, 'submit')" @click="submitReconciliation(row)">提交</el-button>
              <el-button link type="success" :disabled="!canRowAction(row, 'confirm')" @click="confirmSelectedReconciliation(row)">确认</el-button>
              <el-button link type="danger" :disabled="!canRowAction(row, 'reject')" @click="rejectReconciliation(row)">驳回</el-button>
              <el-button link :disabled="!canRowAction(row, 'cancel')" @click="cancelReconciliation(row)">作废</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-table v-else-if="activeStage === 'invoice'" :data="invoices" height="430" size="small" border>
          <el-table-column prop="invoiceNo" label="发票号" min-width="150" fixed />
          <el-table-column prop="counterparty" label="往来单位" min-width="140" />
          <el-table-column prop="invoiceType" label="类型" width="90" />
          <el-table-column prop="amount" label="金额" width="110" />
          <el-table-column prop="issueDate" label="开票日期" width="110" />
          <el-table-column prop="status" label="状态" width="100" />
          <el-table-column prop="linkedDocumentNo" label="关联单据" min-width="140" />
          <el-table-column prop="riskNote" label="风险" min-width="150" show-overflow-tooltip />
        </el-table>

        <template v-else-if="activeStage === 'import'">
          <el-table
            :data="importBatches"
            height="210"
            size="small"
            border
            highlight-current-row
            @current-change="handleImportBatchCurrentChange"
          >
            <el-table-column prop="batchNo" label="批次号" min-width="170" fixed />
            <el-table-column prop="sourceType" label="来源类型" width="130" />
            <el-table-column prop="sourceFileName" label="文件" min-width="180" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="importTag(row.status)" effect="light">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="totalRows" label="总行" width="70" />
            <el-table-column prop="successRows" label="成功" width="70" />
            <el-table-column prop="failedRows" label="失败" width="70" />
            <el-table-column prop="duplicateRows" label="重复" width="70" />
            <el-table-column label="动作" width="210" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openImportBatch(row)">解析结果</el-button>
                <el-button link type="success" @click="reviewBatch(row)">复核</el-button>
                <el-button link type="warning" @click="importBatch(row)">导入</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-table :data="parseResults" height="205" size="small" border class="sub-table">
            <el-table-column prop="rowNo" label="行" width="60" />
            <el-table-column prop="documentType" label="类型" width="130" />
            <el-table-column prop="confidence" label="置信度" width="86" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="normalizedJson" label="标准字段" min-width="300" show-overflow-tooltip />
            <el-table-column prop="reviewNote" label="复核说明" min-width="180" show-overflow-tooltip />
          </el-table>
        </template>

        <el-table v-else-if="activeStage === 'rules'" :data="rules" height="430" size="small" border>
          <el-table-column prop="ruleKey" label="规则键" min-width="160" fixed />
          <el-table-column prop="ruleName" label="规则名" min-width="160" />
          <el-table-column prop="ruleType" label="类型" width="100" />
          <el-table-column prop="enabled" label="启用" width="80">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" effect="light">{{ row.enabled ? '是' : '否' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="version" label="版本" width="80" />
          <el-table-column prop="updatedByName" label="修改人" width="120" />
          <el-table-column prop="ruleJson" label="规则配置" min-width="320" show-overflow-tooltip />
          <el-table-column label="动作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="toggleRule(row)">{{ row.enabled ? '禁用' : '启用' }}</el-button>
            </template>
          </el-table-column>
        </el-table>

        <template v-else-if="activeStage === 'reports'">
          <div class="report-actions">
            <el-button @click="createTrialReport('collection')">催收清单</el-button>
            <el-button @click="createTrialReport('customer_statement')">客户对账单</el-button>
            <el-button @click="createTrialReport('payment_plan')">付款计划</el-button>
            <el-button @click="createTrialReport('finance_daily')">财务日报</el-button>
          </div>
          <el-table :data="exportTasks" height="380" size="small" border>
            <el-table-column prop="exportNo" label="任务号" min-width="160" fixed />
            <el-table-column prop="exportType" label="类型" width="150" />
            <el-table-column prop="exportStatus" label="状态" width="110" />
            <el-table-column prop="fileName" label="文件名" min-width="220" />
            <el-table-column prop="summary" label="说明" min-width="260" show-overflow-tooltip />
            <el-table-column label="动作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="downloadReport(row)">下载</el-button>
              </template>
            </el-table-column>
          </el-table>
        </template>

        <el-table v-else :data="risks" height="430" size="small" border>
          <el-table-column prop="riskType" label="风险类型" min-width="120" fixed />
          <el-table-column prop="counterparty" label="往来单位" min-width="130" />
          <el-table-column prop="sourceNo" label="来源" min-width="140" />
          <el-table-column prop="amount" label="金额" width="110" />
          <el-table-column prop="level" label="级别" width="90">
            <template #default="{ row }">
              <el-tag :type="riskTag(row.level)" effect="light">{{ row.level }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="suggestion" label="处理建议" min-width="220" show-overflow-tooltip />
          <el-table-column prop="owner" label="负责人" width="100" />
          <el-table-column label="动作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="explainRisk(row)">解释</el-button>
              <el-button link type="success" @click="processRisk(row)">处理</el-button>
            </template>
          </el-table-column>
        </el-table>
      </main>

      <aside class="side-panel">
        <div class="panel-title compact">
          <div>
            <strong>AI 风险解释</strong>
            <span>{{ activeRisks.length }} 项待处理</span>
          </div>
        </div>

        <div class="risk-list">
          <article v-for="risk in activeRisks" :key="risk.riskType + risk.sourceNo" :class="risk.level">
            <strong>{{ risk.riskType }}</strong>
            <p>{{ risk.suggestion }}</p>
            <small>{{ risk.counterparty }} / {{ risk.amount }}</small>
          </article>
        </div>

        <div class="audit-box">
          <strong>安全边界</strong>
          <p>付款、转账、核销确认、发票红冲和作废必须由人工确认。AI 只提供匹配、解释、风险识别和文案建议。</p>
        </div>

        <div class="action-stack">
          <button @click="triggerFinanceUpload">上传回单 / 发票</button>
          <button @click="runAiExplain">解释当前匹配</button>
          <button @click="draftCommand = '生成本周应收催收清单'">生成催收清单</button>
          <button @click="draftCommand = '解释当前未核销差异'">解释核销差异</button>
          <button @click="draftCommand = '检查重复付款风险'">检查重复付款</button>
          <button @click="submitApproval">登记核销审批</button>
          <button @click="createExportTask">导出财务日报</button>
          <button @click="runSourcedChat">带引用问答</button>
          <button @click="runStatementDiff">解释对账差异</button>
        </div>

        <el-input
          v-model="draftCommand"
          type="textarea"
          :autosize="{ minRows: 3, maxRows: 4 }"
          placeholder="向 AI 财务助手补充要求"
        />

        <div v-if="sourcedReply" class="audit-box">
          <strong>AI 引用回答</strong>
          <p>{{ sourcedReply.answer }}</p>
          <small v-for="item in sourcedReply.citations || []" :key="item.sourceType + item.sourceNo + item.fieldName">
            {{ item.sourceType }} / {{ item.sourceNo }} / {{ item.fieldName }}={{ item.fieldValue }}
          </small>
        </div>

        <div v-if="rulePreview" class="audit-box">
          <strong>规则预览</strong>
          <p>调整前 {{ rulePreview.beforeScore }} 分，调整后 {{ rulePreview.afterScore }} 分。</p>
          <small>{{ formatList(rulePreview.reasons) }}</small>
        </div>
      </aside>
    </section>

    <el-drawer v-model="reconciliationDrawerVisible" title="核销草稿详情" size="720px">
      <template v-if="reconciliationDetail">
        <div class="detail-meta">
          <strong>{{ reconciliationDetail.reconciliationNo }}</strong>
          <el-tag :type="reconciliationTag(reconciliationDetail.status)" effect="light">{{ reconciliationDetail.status }}</el-tag>
          <span>{{ reconciliationDetail.totalAmount }} / 差异 {{ reconciliationDetail.differenceAmount }}</span>
        </div>
        <el-form :model="reconciliationForm" label-position="top" class="reconciliation-form">
          <div class="form-grid">
            <el-form-item label="差异金额">
              <el-input v-model="reconciliationForm.differenceAmount" :disabled="!reconciliationCanSave" />
            </el-form-item>
            <el-form-item label="差异原因">
              <el-input v-model="reconciliationForm.differenceReason" :disabled="!reconciliationCanSave" placeholder="例如尾差、手续费、折扣、预收预付" />
            </el-form-item>
          </div>
          <el-form-item label="审计说明">
            <el-input
              v-model="reconciliationForm.auditNote"
              type="textarea"
              :autosize="{ minRows: 2, maxRows: 3 }"
              :disabled="!reconciliationCanSave"
            />
          </el-form-item>
        </el-form>
        <div class="drawer-section-title">
          <strong>核销明细</strong>
          <el-button size="small" :disabled="!reconciliationCanSave" @click="addReconciliationLine">添加来源</el-button>
        </div>
        <el-table :data="reconciliationForm.lines" size="small" border>
          <el-table-column label="类型" width="118">
            <template #default="{ row }">
              <el-select v-model="row.lineType" :disabled="!reconciliationCanSave" size="small">
                <el-option label="流水" value="cashflow" />
                <el-option label="应收" value="receivable" />
                <el-option label="应付" value="payable" />
                <el-option label="发票" value="invoice" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="来源单号" min-width="150">
            <template #default="{ row }">
              <el-input v-model="row.sourceNo" :disabled="!reconciliationCanSave" size="small" />
            </template>
          </el-table-column>
          <el-table-column prop="sourceName" label="往来单位" min-width="110" show-overflow-tooltip />
          <el-table-column label="金额" width="120">
            <template #default="{ row }">
              <el-input v-model="row.amount" :disabled="!reconciliationCanSave" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="置信度" width="100">
            <template #default="{ row }">
              <el-input v-model="row.matchConfidence" :disabled="!reconciliationCanSave" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="差异" width="110">
            <template #default="{ row }">
              <el-input v-model="row.differenceAmount" :disabled="!reconciliationCanSave" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="180">
            <template #default="{ row }">
              <el-input v-model="row.note" :disabled="!reconciliationCanSave" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="动作" width="70">
            <template #default="{ $index }">
              <el-button link type="danger" :disabled="!reconciliationCanSave" @click="removeReconciliationLine($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="drawer-actions">
          <el-button :disabled="!reconciliationCanSave" :loading="savingReconciliation" @click="saveReconciliationDraft">保存草稿</el-button>
          <el-button :disabled="!detailActions.includes('submit')" @click="submitReconciliation(reconciliationDetail)">提交复核</el-button>
          <el-button :disabled="reconciliationDetail.status !== 'pending_approval'" @click="submitApproval">登记审批通过</el-button>
          <el-button type="primary" :disabled="!detailActions.includes('confirm')" @click="confirmSelectedReconciliation">人工确认</el-button>
          <el-button type="danger" plain :disabled="!detailActions.includes('reject')" @click="rejectReconciliation(reconciliationDetail)">驳回</el-button>
          <el-button plain :disabled="!detailActions.includes('cancel')" @click="cancelReconciliation(reconciliationDetail)">作废</el-button>
        </div>
        <div class="audit-box drawer-note">
          <strong>审计说明</strong>
          <p>{{ reconciliationDetail.auditNote }}</p>
          <p v-if="reconciliationDetail.differenceReason">差异原因：{{ reconciliationDetail.differenceReason }}</p>
          <p v-if="formatList(reconciliationDetail.riskFlags)">风险：{{ formatList(reconciliationDetail.riskFlags) }}</p>
        </div>
        <div class="audit-list">
          <article v-for="item in reconciliationDetail.auditLogs || []" :key="item.id">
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DataAnalysis, Money } from '@element-plus/icons-vue'
import {
  approveFinanceApproval,
  cancelFinanceReconciliation,
  chatWithFinanceAssistantSources,
  createFinanceImportBatch,
  createFinanceApproval,
  createFinanceExport,
  createFinanceReport,
  confirmFinanceReconciliation,
  createFinanceReconciliation,
  disableFinanceRule,
  downloadFinanceExport,
  enableFinanceRule,
  explainFinanceMatch,
  explainFinanceRisk,
  explainFinanceStatementDiff,
  getFinanceCashflows,
  getFinanceImportBatches,
  getFinanceInvoices,
  getFinanceMatchSuggestions,
  getFinanceOverview,
  getFinancePayables,
  getFinanceParseResults,
  getFinanceReceivables,
  getFinanceReconciliationDetail,
  getFinanceReconciliations,
  getFinanceRules,
  getFinanceRisks,
  handleFinanceRisk,
  importFinanceCashflows,
  importReviewedFinanceBatch,
  previewFinanceRule,
  rejectFinanceReconciliation,
  reviewFinanceImportBatch,
  submitFinanceReconciliation,
  updateFinanceReconciliation,
  uploadFinanceFile
} from '@/api/knowflow/erpFinanceAssistant.js'

const router = useRouter()
const activeStage = ref('receivable')
const loading = ref(false)
const financeFallbackEnabled = import.meta.env.VITE_FINANCE_FALLBACK_ENABLED === 'true'
const draftCommand = ref('')
const overview = ref(null)
const receivables = ref([])
const payables = ref([])
const cashflows = ref([])
const matchSuggestions = ref([])
const selectedMatchRows = ref([])
const reconciliations = ref([])
const selectedReconciliation = ref(null)
const reconciliationDetail = ref(null)
const reconciliationDrawerVisible = ref(false)
const reconciliationForm = ref({ differenceAmount: '', differenceReason: '', auditNote: '', lines: [] })
const deletedReconciliationLineIds = ref([])
const savingReconciliation = ref(false)
const invoices = ref([])
const risks = ref([])
const importBatches = ref([])
const parseResults = ref([])
const selectedImportBatch = ref(null)
const rules = ref([])
const rulePreview = ref(null)
const exportTasks = ref([])
const sourcedReply = ref(null)
const financeFileInputRef = ref(null)

const stageOptions = [
  { key: 'receivable', no: '01', title: '应收', hint: '客户回款 / 账龄' },
  { key: 'payable', no: '02', title: '应付', hint: '付款计划 / 供应商' },
  { key: 'match', no: '03', title: '匹配', hint: '流水 / 单据' },
  { key: 'reconcile', no: '04', title: '核销', hint: '草稿 / 确认' },
  { key: 'invoice', no: '05', title: '发票', hint: '开票 / 收票' },
  { key: 'risk', no: '06', title: '风险', hint: '逾期 / 重复付款' },
  { key: 'import', no: '07', title: '导入', hint: '解析 / 复核' },
  { key: 'rules', no: '08', title: '规则', hint: '匹配 / 审批' },
  { key: 'reports', no: '09', title: '报表', hint: '催收 / 对账' }
]

const activeStageMeta = computed(() => ({
  receivable: { title: '应收账款', description: '查看客户应收、未收金额、到期日和账龄风险。' },
  payable: { title: '应付账款', description: '查看供应商待付、付款条件、付款计划和审批状态。' },
  match: { title: '收付款匹配', description: '用 AI 推荐银行流水与业务单据、发票之间的匹配关系。' },
  reconcile: { title: '核销草稿', description: '查看、提交、驳回、作废和人工确认核销草稿。' },
  invoice: { title: '发票校验', description: '跟踪销项发票、进项发票、红冲、作废和缺票风险。' },
  risk: { title: '风险队列', description: '集中处理逾期应收、重复付款、金额差异和异常发票。' },
  import: { title: '真实数据导入', description: '上传银行流水、客户对账单或发票文件，解析后人工复核再导入。' },
  rules: { title: '规则中心', description: '配置匹配权重、尾差容忍、审批阈值和风险规则。' },
  reports: { title: '试点报表', description: '生成催收清单、客户对账单、付款计划和财务日报。' }
}[activeStage.value]))

const summaryCards = computed(() => overview.value?.metrics || [
  { label: '应收余额', value: '￥428,600', hint: '后端不可用时展示本地验收数据' },
  { label: '应付余额', value: '￥236,400', hint: '7 天内到期' },
  { label: '待核销流水', value: '12', hint: '收款 8 / 付款 4' },
  { label: '财务风险', value: '5', hint: '含重复付款风险' }
])

const matchRows = computed(() => {
  if (matchSuggestions.value.length) return matchSuggestions.value
  return cashflows.value.map(flow => ({
    cashflowNo: flow.cashflowNo,
    counterparty: flow.counterparty,
    direction: flow.direction,
    amount: flow.amount,
    matchedDocumentNo: flow.matchedDocumentNo || '待匹配',
    targetAmount: '-',
    score: '-',
    confidence: flow.matchConfidence || '-',
    differenceAmount: flow.differenceAmount || '0',
    riskFlags: [],
    suggestion: flow.status
  }))
})

const activeRisks = computed(() => risks.value.slice(0, 5))
const detailActions = computed(() => reconciliationDetail.value?.availableActions || [])
const reconciliationCanSave = computed(() => detailActions.value.includes('save'))

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const [overviewData, receivableData, payableData, cashflowData, invoiceData, riskData, reconciliationData] = await Promise.all([
      getFinanceOverview(),
      getFinanceReceivables(),
      getFinancePayables(),
      getFinanceCashflows(),
      getFinanceInvoices(),
      getFinanceRisks(),
      getFinanceReconciliations()
    ])
    overview.value = overviewData
    receivables.value = receivableData
    payables.value = payableData
    cashflows.value = cashflowData
    invoices.value = invoiceData
    risks.value = riskData
    reconciliations.value = reconciliationData
    await loadPhase4Data()
  } catch (error) {
    if (financeFallbackEnabled) {
      applyFallbackData()
      ElMessage.warning('财务后端暂不可用，已使用前端验收数据')
    } else {
      clearFinanceData()
      ElMessage.error('财务后端不可用，请检查服务和权限配置')
    }
  } finally {
    loading.value = false
  }
}

async function loadPhase4Data() {
  const [batchData, ruleData] = await Promise.all([
    getFinanceImportBatches().catch(() => []),
    getFinanceRules().catch(() => [])
  ])
  importBatches.value = batchData
  rules.value = ruleData
}

async function runMatch() {
  try {
    matchSuggestions.value = await getFinanceMatchSuggestions({ scope: 'current-week' })
    activeStage.value = 'match'
    ElMessage.success('已生成收付款匹配建议')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '匹配建议生成失败'))
  }
}

async function createReconciliation() {
  try {
    const rows = selectedMatchRows.value.length ? selectedMatchRows.value : matchRows.value.slice(0, 2)
    const draft = await createFinanceReconciliation({
      suggestionIds: rows.map(row => row.id).filter(Boolean),
      cashflowNos: rows.map(row => row.cashflowNo),
      operatorName: '谢捷'
    })
    selectedReconciliation.value = draft
    reconciliationDetail.value = draft
    activeStage.value = 'reconcile'
    await loadReconciliations()
    ElMessage.success(`核销草稿 ${draft.reconciliationNo} 已生成，等待人工确认`)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '核销草稿生成失败'))
  }
}

async function loadReconciliations() {
  reconciliations.value = await getFinanceReconciliations()
}

async function openReconciliation(row) {
  reconciliationDetail.value = await getFinanceReconciliationDetail(row.reconciliationId)
  selectedReconciliation.value = reconciliationDetail.value
  hydrateReconciliationForm(reconciliationDetail.value)
  reconciliationDrawerVisible.value = true
}

function handleReconciliationCurrentChange(row) {
  selectedReconciliation.value = row
}

async function submitReconciliation(row) {
  const target = row || selectedReconciliation.value
  if (!target) return
  await ElMessageBox.confirm(`确认提交 ${target.reconciliationNo} 进入复核/审批流程？`, '提交核销草稿', {
    type: 'warning',
    confirmButtonText: '提交',
    cancelButtonText: '取消'
  })
  const result = await submitFinanceReconciliation(target.reconciliationId)
  selectedReconciliation.value = result
  reconciliationDetail.value = result
  hydrateReconciliationForm(result)
  await loadReconciliations()
  ElMessage.success('核销草稿已提交复核')
}

async function rejectReconciliation(row) {
  const target = row || selectedReconciliation.value
  if (!target) return
  const { value } = await ElMessageBox.prompt('请填写驳回原因，系统会写入审计日志。', `驳回 ${target.reconciliationNo}`, {
    inputValue: '人工复核不通过，需要重新匹配',
    inputPlaceholder: '驳回原因',
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputValidator: value => value?.trim() ? true : '必须填写驳回原因'
  })
  const result = await rejectFinanceReconciliation({ reconciliationId: target.reconciliationId, data: { reason: value } })
  reconciliationDetail.value = result
  selectedReconciliation.value = result
  hydrateReconciliationForm(result)
  await loadReconciliations()
  ElMessage.success('核销草稿已驳回')
}

async function cancelReconciliation(row) {
  const target = row || selectedReconciliation.value
  if (!target) return
  const { value } = await ElMessageBox.prompt('请填写作废原因，作废后不能再次确认。', `作废 ${target.reconciliationNo}`, {
    inputValue: '业务已取消，本次核销草稿作废',
    inputPlaceholder: '作废原因',
    confirmButtonText: '作废',
    cancelButtonText: '取消',
    inputValidator: value => value?.trim() ? true : '必须填写作废原因'
  })
  const result = await cancelFinanceReconciliation({ reconciliationId: target.reconciliationId, data: { reason: value } })
  reconciliationDetail.value = result
  selectedReconciliation.value = result
  hydrateReconciliationForm(result)
  await loadReconciliations()
  ElMessage.success('核销草稿已作废')
}

async function confirmSelectedReconciliation(row) {
  const target = row || reconciliationDetail.value || selectedReconciliation.value
  if (!target) return
  await ElMessageBox.confirm(`确认核销 ${target.reconciliationNo}？确认后会写入应收/应付与流水状态，并保留审计记录。`, '人工确认核销', {
    type: 'warning',
    confirmButtonText: '确认核销',
    cancelButtonText: '取消'
  })
  const result = await confirmFinanceReconciliation(target.reconciliationId)
  selectedReconciliation.value = result
  reconciliationDetail.value = result
  hydrateReconciliationForm(result)
  await loadData()
  activeStage.value = 'reconcile'
  ElMessage.success(`核销 ${result.reconciliationNo} 已人工确认`)
}

function hydrateReconciliationForm(detail) {
  deletedReconciliationLineIds.value = []
  reconciliationForm.value = {
    differenceAmount: detail?.differenceAmount || '￥0',
    differenceReason: detail?.differenceReason || '',
    auditNote: detail?.auditNote || '',
    lines: (detail?.lines || []).map(line => ({ ...line, action: 'update' }))
  }
}

function addReconciliationLine() {
  reconciliationForm.value.lines.push({
    id: null,
    action: 'add',
    lineType: 'receivable',
    sourceNo: '',
    sourceName: '-',
    amount: '￥0',
    matchConfidence: '',
    differenceAmount: '￥0',
    note: '人工新增来源明细'
  })
}

function removeReconciliationLine(index) {
  const [removed] = reconciliationForm.value.lines.splice(index, 1)
  if (removed?.id) {
    deletedReconciliationLineIds.value.push(removed.id)
  }
}

async function saveReconciliationDraft() {
  if (!reconciliationDetail.value) return
  savingReconciliation.value = true
  try {
    const lines = [
      ...reconciliationForm.value.lines.map(line => ({
        id: line.id,
        action: line.action || (line.id ? 'update' : 'add'),
        lineType: line.lineType,
        sourceNo: line.sourceNo,
        amount: line.amount,
        matchConfidence: line.matchConfidence,
        differenceAmount: line.differenceAmount,
        note: line.note
      })),
      ...deletedReconciliationLineIds.value.map(id => ({ id, action: 'delete' }))
    ]
    const result = await updateFinanceReconciliation({
      reconciliationId: reconciliationDetail.value.reconciliationId,
      data: {
        differenceAmount: reconciliationForm.value.differenceAmount,
        differenceReason: reconciliationForm.value.differenceReason,
        auditNote: reconciliationForm.value.auditNote,
        lines
      }
    })
    reconciliationDetail.value = result
    selectedReconciliation.value = result
    hydrateReconciliationForm(result)
    await loadReconciliations()
    ElMessage.success('核销草稿已保存，差异和审计记录已更新')
  } finally {
    savingReconciliation.value = false
  }
}

function triggerFinanceUpload() {
  financeFileInputRef.value?.click()
}

async function handleFinanceFileChange(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  try {
    if (activeStage.value === 'import') {
      const sourceType = file.name.includes('对账') ? 'customer_statement' : file.name.includes('发票') ? 'invoice' : 'bank_statement'
      const batch = await createFinanceImportBatch({ file, sourceType })
      selectedImportBatch.value = batch
      parseResults.value = await getFinanceParseResults(batch.id)
      await loadPhase4Data()
      draftCommand.value = `已创建导入批次 ${batch.batchNo}，请复核 ${batch.totalRows} 条解析结果。`
      ElMessage.success('试点文件已解析，等待人工复核')
      return
    }
    const isCashflowImport = activeStage.value === 'match' || activeStage.value === 'reconcile'
    const result = isCashflowImport
      ? await importFinanceCashflows({ file, purpose: 'cashflow' })
      : await uploadFinanceFile({ file, purpose: activeStage.value === 'invoice' ? 'invoice' : 'cashflow' })
    draftCommand.value = result.parseSummary
    ElMessage.success('财务文件已上传并生成识别记录')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '财务文件处理失败'))
  }
}

function handleImportBatchCurrentChange(row) {
  selectedImportBatch.value = row
}

async function openImportBatch(row) {
  selectedImportBatch.value = row
  parseResults.value = await getFinanceParseResults(row.id)
}

async function reviewBatch(row) {
  const target = row || selectedImportBatch.value
  if (!target) return
  const batch = await reviewFinanceImportBatch({ batchId: target.id, data: { forceLowConfidence: false } })
  selectedImportBatch.value = batch
  parseResults.value = await getFinanceParseResults(batch.id)
  await loadPhase4Data()
  ElMessage.success('导入批次已复核')
}

async function importBatch(row) {
  const target = row || selectedImportBatch.value
  if (!target) return
  const batch = await importReviewedFinanceBatch(target.id)
  selectedImportBatch.value = batch
  await Promise.all([loadData(), openImportBatch(batch)])
  ElMessage.success('已导入复核通过的财务数据')
}

async function previewCurrentRule() {
  const firstRule = rules.value.find(item => item.ruleKey === 'matching.default')
  rulePreview.value = await previewFinanceRule(firstRule ? { ruleJson: firstRule.ruleJson } : {})
  ElMessage.success('规则预览已生成')
}

async function toggleRule(row) {
  const updated = row.enabled ? await disableFinanceRule(row.ruleKey) : await enableFinanceRule(row.ruleKey)
  rules.value = rules.value.map(item => item.ruleKey === updated.ruleKey ? updated : item)
  ElMessage.success(updated.enabled ? '规则已启用' : '规则已禁用')
}

async function explainRisk(row) {
  const result = await explainFinanceRisk({ riskId: row.id })
  sourcedReply.value = result
  draftCommand.value = result.answer
}

async function processRisk(row) {
  await handleFinanceRisk({ riskId: row.id, action: 'process', data: { note: '试点处理中，已同步负责人跟进。' } })
  risks.value = await getFinanceRisks()
  ElMessage.success('风险处理记录已写入')
}

async function createTrialReport(reportType) {
  const task = await createFinanceReport({ reportType, data: { counterparty: '' } })
  exportTasks.value.unshift(task)
  ElMessage.success(`已生成 ${task.fileName}`)
}

async function downloadReport(row) {
  const response = await downloadFinanceExport(row.id)
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = row.fileName || 'finance-report.csv'
  link.click()
  URL.revokeObjectURL(url)
}

async function runSourcedChat() {
  const result = await chatWithFinanceAssistantSources({ message: draftCommand.value || '本周最应该催收哪些客户？' })
  sourcedReply.value = result
  draftCommand.value = result.answer
}

async function runStatementDiff() {
  const result = await explainFinanceStatementDiff({ counterparty: '' })
  sourcedReply.value = result
  draftCommand.value = result.answer
}

async function runAiExplain() {
  try {
    const row = selectedMatchRows.value[0] || matchRows.value[0]
    const result = await explainFinanceMatch({ suggestionId: row?.id })
    draftCommand.value = [result.answer, ...(result.sources || []).map(item => `来源：${item}`)].join('\n')
  } catch (error) {
    ElMessage.warning('暂无可解释的匹配建议，请先生成智能匹配')
  }
}

async function submitApproval() {
  try {
    const target = reconciliationDetail.value || selectedReconciliation.value
    const approval = await createFinanceApproval({
      approvalType: 'reconciliation',
      reconciliationId: target?.reconciliationId,
      sourceNo: target?.reconciliationNo || 'PAY-24019',
      amount: target?.totalAmount || 92400,
      reason: target ? `核销草稿 ${target.reconciliationNo} 风险复核通过` : '重复付款风险复核后提交审批'
    })
    await approveFinanceApproval({ approvalId: approval.id, data: { approverName: '财务主管' } })
    if (target) {
      reconciliationDetail.value = await getFinanceReconciliationDetail(target.reconciliationId)
      selectedReconciliation.value = reconciliationDetail.value
      hydrateReconciliationForm(reconciliationDetail.value)
    }
    ElMessage.success(`审批 ${approval.approvalNo} 已登记并通过`)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '审批登记失败'))
  }
}

async function createExportTask() {
  try {
    const task = await createFinanceExport({ exportType: 'finance_daily', createdBy: '财务人员' })
    ElMessage.success(`已生成 ${task.fileName}`)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '导出任务生成失败'))
  }
}

function canRowAction(row, action) {
  if (!row) return false
  if (row.availableActions) return row.availableActions.includes(action)
  const status = row.status
  const map = {
    save: ['draft', 'rejected'],
    submit: ['draft', 'rejected'],
    confirm: ['pending_review', 'pending_approval'],
    reject: ['draft', 'pending_review', 'pending_approval'],
    cancel: ['draft', 'pending_review', 'pending_approval']
  }
  return (map[action] || []).includes(status)
}

function apiErrorMessage(error, fallback) {
  return error?.response?.data?.message || error?.response?.data?.error || error?.message || fallback
}

function statusTag(status) {
  if (String(status).includes('逾期') || String(status).includes('缺')) return 'warning'
  if (String(status).includes('已')) return 'success'
  return 'info'
}

function riskTag(level) {
  if (level === '高') return 'danger'
  if (level === '中') return 'warning'
  return 'info'
}

function reconciliationTag(status) {
  if (status === 'confirmed') return 'success'
  if (status === 'pending_approval') return 'danger'
  if (status === 'pending_review') return 'warning'
  if (status === 'rejected' || status === 'cancelled') return 'info'
  return 'primary'
}

function importTag(status) {
  if (status === 'imported') return 'success'
  if (status === 'failed' || status === 'cancelled') return 'danger'
  if (status === 'reviewed' || status === 'parsed') return 'warning'
  return 'info'
}

function formatList(value) {
  if (!value) return ''
  if (Array.isArray(value)) return value.join('、')
  return String(value)
}

function applyFallbackData() {
  receivables.value = [
    { customerName: '华南客户 A', sourceNo: 'SO-24018', invoiceNo: 'INV-240511', dueDate: '2026-04-26', amount: '￥126,000', unpaidAmount: '￥126,000', ageDays: 35, status: '逾期' },
    { customerName: '华东客户 B', sourceNo: 'SO-24019', invoiceNo: '待开票', dueDate: '2026-05-08', amount: '￥86,000', unpaidAmount: '￥86,000', ageDays: 12, status: '待开票' }
  ]
  payables.value = [
    { supplierName: 'ABS 供应商', sourceNo: 'PO-8821', invoiceNo: 'PINV-8812', dueDate: '2026-05-06', amount: '￥92,400', unpaidAmount: '￥92,400', paymentTerm: '月结 30 天', status: '待审批' }
  ]
  cashflows.value = [
    { cashflowNo: 'BK-20260501001', counterparty: '华南客户 A', direction: '收款', amount: '￥126,000', matchedDocumentNo: 'SO-24018', matchConfidence: '98%', differenceAmount: '0', status: '可核销' }
  ]
  reconciliations.value = []
  invoices.value = [
    { invoiceNo: 'INV-240511', counterparty: '华南客户 A', invoiceType: '销项', amount: '￥126,000', issueDate: '2026-04-01', status: '已开票', linkedDocumentNo: 'SO-24018', riskNote: '正常' }
  ]
  risks.value = [
    { riskType: '逾期应收', counterparty: '华南客户 A', sourceNo: 'SO-24018', amount: '￥126,000', level: '中', suggestion: '生成催收提醒并同步销售负责人。', owner: '应收会计' }
  ]
  importBatches.value = []
  parseResults.value = []
  rules.value = []
  exportTasks.value = []
}

function clearFinanceData() {
  overview.value = null
  receivables.value = []
  payables.value = []
  cashflows.value = []
  reconciliations.value = []
  invoices.value = []
  risks.value = []
  importBatches.value = []
  parseResults.value = []
  rules.value = []
  exportTasks.value = []
}
</script>

<style scoped>
.finance-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hidden-file-input {
  display: none;
}

.page-header {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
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

.header-actions,
.panel-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.summary-grid article {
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

.stage-switch {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 10px;
}

.stage-switch button {
  min-height: 72px;
  padding: 12px;
  text-align: left;
  background: #fff;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
}

.stage-switch button.active {
  background: #eff6ff;
  border-color: #3b82f6;
  box-shadow: inset 0 -3px 0 #3b82f6;
}

.stage-switch span,
.stage-switch small {
  display: block;
  color: #64748b;
}

.stage-switch strong {
  display: block;
  margin: 4px 0;
  color: #0f172a;
}

.finance-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 14px;
}

.main-panel,
.side-panel {
  min-width: 0;
  padding: 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.panel-title strong {
  display: block;
  color: #0f172a;
  font-size: 16px;
}

.panel-title span {
  display: block;
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.risk-list article {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.risk-list article.高 {
  background: #fef2f2;
  border-color: #fecaca;
}

.risk-list article.中 {
  background: #fff7ed;
  border-color: #fed7aa;
}

.risk-list strong,
.risk-list small {
  display: block;
}

.risk-list p {
  margin: 6px 0;
  color: #475569;
  line-height: 1.5;
}

.audit-box {
  margin: 14px 0;
  padding: 12px;
  color: #334155;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.audit-box p {
  margin: 6px 0 0;
  line-height: 1.6;
}

.action-stack {
  display: grid;
  gap: 8px;
  margin-bottom: 12px;
}

.action-stack button {
  min-height: 34px;
  color: #0f766e;
  font-weight: 700;
  background: #ecfeff;
  border: 1px solid #99f6e4;
  border-radius: 8px;
}

.detail-meta {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
  color: #0f172a;
}

.drawer-actions {
  flex-wrap: wrap;
  display: flex;
  gap: 10px;
  margin: 14px 0;
}

.reconciliation-form {
  margin-bottom: 14px;
}

.form-grid {
  display: grid;
  grid-template-columns: minmax(0, 160px) minmax(0, 1fr);
  gap: 12px;
}

.drawer-section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 14px 0 10px;
}

.drawer-section-title strong {
  color: #0f172a;
}

.drawer-note {
  margin-top: 14px;
}

.audit-list {
  display: grid;
  gap: 10px;
  margin-top: 14px;
}

.audit-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.audit-list strong,
.audit-list small {
  display: block;
}

.audit-list small {
  margin-top: 4px;
  color: #64748b;
}

.audit-list p {
  margin: 6px 0 0;
  color: #475569;
  line-height: 1.5;
  word-break: break-word;
}

.sub-table {
  margin-top: 14px;
}

.report-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 12px;
}

.audit-box small {
  display: block;
  margin-top: 6px;
  color: #64748b;
  line-height: 1.5;
}

@media (max-width: 1120px) {
  .summary-grid,
  .stage-switch,
  .finance-layout {
    grid-template-columns: 1fr;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
