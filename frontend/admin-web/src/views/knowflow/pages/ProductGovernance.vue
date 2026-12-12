<template>
  <div class="governance-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 商品主数据治理</span>
        <h1>商品治理中心</h1>
        <p>围绕商品质量、变更审批、重复合并、AI 反馈和解析任务，持续守住主数据质量。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
        <el-button :icon="Search" :loading="scanning" @click="handleScanQuality">质量扫描</el-button>
        <el-button type="primary" :icon="Connection" :loading="mergeScanning" @click="handleScanMerge">扫描重复</el-button>
      </div>
    </header>

    <section class="metric-grid">
      <div v-for="metric in metricCards" :key="metric.key" class="metric-card">
        <span>{{ metric.label }}</span>
        <strong>{{ metric.value }}</strong>
        <small>{{ metric.hint }}</small>
      </div>
    </section>

    <el-alert
      v-if="apiUnavailable"
      class="api-alert"
      type="warning"
      :closable="false"
      title="商品治理接口暂不可用"
      description="请确认后端已启动到最新第四阶段代码，或等待数据库自动初始化完成后刷新。"
      show-icon
    />

    <el-tabs v-model="activeTab" class="governance-tabs">
      <el-tab-pane label="质量问题" name="issues">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>质量问题队列</strong>
              <span>字段缺失、重复风险、引用异常会进入这里。</span>
            </div>
            <el-button size="small" @click="router.push('/knowflow/erp/products')">查看商品资料</el-button>
          </div>
          <el-table :data="dashboard.qualityIssues || []" size="small" height="360" border>
            <el-table-column prop="productId" label="商品ID" width="90" />
            <el-table-column prop="issueLevel" label="级别" width="90">
              <template #default="{ row }">
                <el-tag :type="issueType(row.issueLevel)" size="small">{{ issueText(row.issueLevel) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="fieldName" label="字段" width="120" />
            <el-table-column prop="issueMessage" label="问题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="suggestion" label="建议" min-width="240" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="createdAt" label="发现时间" min-width="160" show-overflow-tooltip />
          </el-table>
        </section>
      </el-tab-pane>

      <el-tab-pane label="变更审批" name="changes">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>商品变更单</strong>
              <span>高风险字段先生成变更单，审批后发布为新版本。</span>
            </div>
            <el-button size="small" type="primary" @click="changeDialogVisible = true">创建变更单</el-button>
          </div>
          <el-table :data="changeRequests" size="small" height="360" border>
            <el-table-column prop="id" label="变更单" width="90" />
            <el-table-column prop="productId" label="商品ID" width="90" />
            <el-table-column prop="requestType" label="类型" width="90" />
            <el-table-column prop="riskLevel" label="风险" width="90">
              <template #default="{ row }">
                <el-tag :type="riskType(row.riskLevel)" size="small">{{ riskText(row.riskLevel) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="requestStatus" label="状态" width="130">
              <template #default="{ row }">{{ statusText(row.requestStatus) }}</template>
            </el-table-column>
            <el-table-column prop="aiImpactSummary" label="AI 影响分析" min-width="260" show-overflow-tooltip />
            <el-table-column prop="submitterName" label="提交人" width="100" />
            <el-table-column prop="createdAt" label="创建时间" min-width="150" show-overflow-tooltip />
            <el-table-column label="操作" width="230" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openChange(row)">查看</el-button>
                <el-button link :disabled="row.requestStatus !== 'pending_approval' && row.requestStatus !== 'draft'" @click="approveChange(row)">审批</el-button>
                <el-button link type="success" :disabled="row.requestStatus !== 'approved'" @click="publishChange(row)">发布</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </el-tab-pane>

      <el-tab-pane label="重复合并" name="merge">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>历史重复治理</strong>
              <span>对已有商品库进行重复扫描，合并前先看影响范围。</span>
            </div>
            <el-button size="small" type="primary" :loading="mergeScanning" @click="handleScanMerge">重新扫描</el-button>
          </div>
          <el-table :data="mergeTasks" size="small" height="360" border>
            <el-table-column prop="id" label="任务" width="80" />
            <el-table-column prop="taskName" label="任务名称" min-width="220" show-overflow-tooltip />
            <el-table-column prop="masterProductId" label="主商品" width="90" />
            <el-table-column prop="riskLevel" label="风险" width="90">
              <template #default="{ row }">
                <el-tag :type="riskType(row.riskLevel)" size="small">{{ riskText(row.riskLevel) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="mergeStatus" label="状态" width="110">
              <template #default="{ row }">{{ mergeStatusText(row.mergeStatus) }}</template>
            </el-table-column>
            <el-table-column prop="aiReason" label="AI 合并建议" min-width="300" show-overflow-tooltip />
            <el-table-column label="操作" width="210" fixed="right">
              <template #default="{ row }">
                <el-button link :disabled="row.mergeStatus !== 'pending'" @click="approveMerge(row)">审批</el-button>
                <el-button link type="success" :disabled="row.mergeStatus !== 'approved'" @click="executeMerge(row)">执行</el-button>
                <el-button link type="info" :disabled="row.mergeStatus === 'merged'" @click="ignoreMerge(row)">忽略</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </el-tab-pane>

      <el-tab-pane label="AI 反馈样本" name="feedback">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>AI 反馈与金标样本</strong>
              <span>把人工采纳、拒绝和修正沉淀成后续评测数据。</span>
            </div>
            <el-button size="small" type="primary" @click="feedbackDialogVisible = true">新增样本</el-button>
          </div>
          <div class="feedback-summary">
            <span>样本总数：{{ feedbackMetrics.total || 0 }}</span>
            <span>金标：{{ feedbackMetrics.golden || 0 }}</span>
            <span>近期采纳率：{{ feedbackMetrics.recentAdoptionRate || 0 }}%</span>
          </div>
          <el-table :data="feedbackSamples" size="small" height="310" border>
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="sampleType" label="类型" width="100" />
            <el-table-column prop="sourceType" label="来源" width="110" />
            <el-table-column prop="sourceId" label="来源ID" width="90" />
            <el-table-column prop="isGolden" label="金标" width="80">
              <template #default="{ row }">
                <el-tag :type="row.isGolden ? 'success' : 'info'" size="small">{{ row.isGolden ? '是' : '否' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="modelVersion" label="模型" width="120" />
            <el-table-column prop="createdAt" label="创建时间" min-width="150" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :disabled="row.isGolden" @click="markGolden(row)">设为金标</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </el-tab-pane>

      <el-tab-pane label="解析任务" name="parser">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>解析任务队列</strong>
              <span>上传后的 Excel、PDF、PPT、图片统一进入解析任务，失败可重试。</span>
            </div>
            <el-button size="small" @click="loadParserJobs">刷新任务</el-button>
          </div>
          <el-table :data="parserJobs" size="small" height="360" border>
            <el-table-column prop="id" label="任务" width="80" />
            <el-table-column prop="fileId" label="文件" width="90" />
            <el-table-column prop="taskId" label="导入任务" width="100" />
            <el-table-column prop="parserType" label="解析器" width="100" />
            <el-table-column prop="jobStatus" label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="parserType(row.jobStatus)" size="small">{{ parserText(row.jobStatus) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="extractedCount" label="抽取" width="80" />
            <el-table-column prop="warningCount" label="警告" width="80" />
            <el-table-column prop="errorCount" label="错误" width="80" />
            <el-table-column prop="failureMessage" label="失败原因" min-width="220" show-overflow-tooltip />
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link @click="retryParser(row)">重试</el-button>
                <el-button link type="primary" @click="switchParser(row)">切换解析器</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </el-tab-pane>

      <el-tab-pane label="质量规则" name="rules">
        <section class="panel">
          <div class="panel-head">
            <div>
              <strong>质量规则</strong>
              <span>第四阶段先提供基础规则管理，后续可扩展为可配置规则引擎。</span>
            </div>
          </div>
          <el-table :data="dashboard.rules || []" size="small" height="360" border>
            <el-table-column prop="ruleCode" label="编码" width="140" />
            <el-table-column prop="ruleName" label="规则" min-width="180" />
            <el-table-column prop="ruleType" label="类型" width="120" />
            <el-table-column prop="severity" label="级别" width="100" />
            <el-table-column prop="enabled" label="启用" width="90">
              <template #default="{ row }">{{ row.enabled ? '启用' : '停用' }}</template>
            </el-table-column>
            <el-table-column prop="updatedAt" label="更新时间" min-width="150" show-overflow-tooltip />
          </el-table>
        </section>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="changeDialogVisible" title="创建商品变更单" width="520px">
      <el-form :model="changeForm" label-width="100px">
        <el-form-item label="商品ID"><el-input v-model="changeForm.productId" placeholder="输入要治理的商品 ID" /></el-form-item>
        <el-form-item label="商品名称"><el-input v-model="changeForm.productName" placeholder="可选，修改后名称" /></el-form-item>
        <el-form-item label="规格型号"><el-input v-model="changeForm.specModel" placeholder="可选，修改后规格" /></el-form-item>
        <el-form-item label="单位"><el-input v-model="changeForm.unit" placeholder="可选，修改后单位" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="changeForm.status" clearable placeholder="可选，修改状态" style="width: 100%">
            <el-option label="启用" value="active" />
            <el-option label="停用" value="disabled" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingChange" @click="createChange">创建并提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="changeDetailVisible" title="变更单详情" width="680px">
      <div v-if="changeDetail.changeRequest" class="change-detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="变更单">{{ changeDetail.changeRequest.id }}</el-descriptions-item>
          <el-descriptions-item label="商品">{{ changeDetail.changeRequest.productId }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(changeDetail.changeRequest.requestStatus) }}</el-descriptions-item>
          <el-descriptions-item label="风险">{{ riskText(changeDetail.changeRequest.riskLevel) }}</el-descriptions-item>
          <el-descriptions-item label="影响分析" :span="2">{{ changeDetail.changeRequest.aiImpactSummary }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="changeDetail.changedFields || []" size="small" border class="change-fields">
          <el-table-column prop="field" label="字段" width="120" />
          <el-table-column prop="before" label="变更前" min-width="180" show-overflow-tooltip />
          <el-table-column prop="after" label="变更后" min-width="180" show-overflow-tooltip />
          <el-table-column prop="risk" label="风险" width="90" />
        </el-table>
      </div>
    </el-dialog>

    <el-dialog v-model="feedbackDialogVisible" title="新增 AI 反馈样本" width="520px">
      <el-form :model="feedbackForm" label-width="100px">
        <el-form-item label="样本类型">
          <el-select v-model="feedbackForm.sampleType" style="width: 100%">
            <el-option label="字段映射" value="mapping" />
            <el-option label="修复建议" value="fix" />
            <el-option label="判重" value="dedup" />
            <el-option label="解析" value="parse" />
            <el-option label="变更" value="change" />
            <el-option label="合并" value="merge" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源类型"><el-input v-model="feedbackForm.sourceType" placeholder="task / row / change / merge" /></el-form-item>
        <el-form-item label="来源ID"><el-input v-model="feedbackForm.sourceId" /></el-form-item>
        <el-form-item label="人工结论">
          <el-select v-model="feedbackForm.decision" style="width: 100%">
            <el-option label="采纳 AI 建议" value="accepted" />
            <el-option label="拒绝 AI 建议" value="rejected" />
            <el-option label="人工修正" value="corrected" />
          </el-select>
        </el-form-item>
        <el-form-item label="设为金标"><el-switch v-model="feedbackForm.isGolden" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="feedbackDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingFeedback" @click="createFeedback">保存样本</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Connection, Refresh, Search } from '@element-plus/icons-vue'
import {
  approveProductChangeRequest,
  approveProductMergeTask,
  createProductAiFeedbackSample,
  createProductChangeRequest,
  executeProductMergeTask,
  getProductAiFeedbackMetrics,
  getProductAiFeedbackSamples,
  getProductChangeRequest,
  getProductChangeRequests,
  getProductGovernanceDashboard,
  getProductMergeTasks,
  getProductParserJobs,
  ignoreProductMergeTask,
  markProductAiFeedbackGolden,
  publishProductChangeRequest,
  retryProductParserJob,
  scanProductGovernance,
  scanProductMergeTasks,
  switchProductParser
} from '@/api/knowflow/erpProductAssistant.js'

const router = useRouter()
const loading = ref(false)
const scanning = ref(false)
const mergeScanning = ref(false)
const apiUnavailable = ref(false)
const activeTab = ref('issues')

const dashboard = ref({})
const changeRequests = ref([])
const mergeTasks = ref([])
const feedbackSamples = ref([])
const feedbackMetrics = ref({})
const parserJobs = ref([])

const changeDialogVisible = ref(false)
const changeDetailVisible = ref(false)
const feedbackDialogVisible = ref(false)
const savingChange = ref(false)
const savingFeedback = ref(false)
const changeDetail = ref({})

const changeForm = reactive({
  productId: '',
  productName: '',
  specModel: '',
  unit: '',
  status: ''
})

const feedbackForm = reactive({
  sampleType: 'dedup',
  sourceType: 'manual',
  sourceId: '',
  decision: 'accepted',
  isGolden: false
})

const metricCards = computed(() => {
  const metrics = dashboard.value.metrics || {}
  return [
    { key: 'score', label: '质量分', value: metrics.qualityScore ?? '-', hint: '由问题数和重复风险综合计算' },
    { key: 'complete', label: '完整率', value: `${metrics.completeRate ?? 0}%`, hint: '名称、单位、规格、分类、税率' },
    { key: 'duplicate', label: '重复风险', value: metrics.duplicateRiskCount ?? 0, hint: '历史商品疑似重复分组' },
    { key: 'change', label: '待处理变更', value: metrics.pendingChangeCount ?? 0, hint: '草稿、待审批、已审批未发布' },
    { key: 'merge', label: '待合并任务', value: metrics.pendingMergeCount ?? 0, hint: '历史重复治理任务' },
    { key: 'parser', label: '解析失败率', value: `${metrics.parserFailureRate ?? 0}%`, hint: '失败或人工复核任务占比' }
  ]
})

onMounted(() => {
  reload()
})

async function reload() {
  loading.value = true
  apiUnavailable.value = false
  try {
    dashboard.value = await getProductGovernanceDashboard()
    changeRequests.value = dashboard.value.changeRequests || await getProductChangeRequests({ pageSize: 20 })
    mergeTasks.value = dashboard.value.mergeTasks || await getProductMergeTasks({ pageSize: 20 })
    parserJobs.value = dashboard.value.parserJobs || await getProductParserJobs({ pageSize: 20 })
    feedbackMetrics.value = dashboard.value.aiFeedback || await getProductAiFeedbackMetrics()
    feedbackSamples.value = await getProductAiFeedbackSamples({ pageSize: 20 })
  } catch (error) {
    apiUnavailable.value = true
    ElMessage.error(error?.response?.data?.message || error.message || '商品治理数据加载失败')
  } finally {
    loading.value = false
  }
}

async function handleScanQuality() {
  scanning.value = true
  try {
    dashboard.value = await scanProductGovernance({ operatorName: '数据治理专员' })
    await reload()
    ElMessage.success('质量扫描完成')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '质量扫描失败')
  } finally {
    scanning.value = false
  }
}

async function handleScanMerge() {
  mergeScanning.value = true
  try {
    const result = await scanProductMergeTasks({ operatorName: '数据治理专员' })
    mergeTasks.value = result.mergeTasks || []
    await reload()
    ElMessage.success(`重复扫描完成，新建 ${result.createdCount || 0} 个合并任务`)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '重复扫描失败')
  } finally {
    mergeScanning.value = false
  }
}

async function createChange() {
  if (!changeForm.productId) {
    ElMessage.warning('请先输入商品 ID')
    return
  }
  const after = {}
  ;['productName', 'specModel', 'unit', 'status'].forEach(field => {
    if (changeForm[field]) after[field] = changeForm[field]
  })
  if (!Object.keys(after).length) {
    ElMessage.warning('请至少填写一个变更字段')
    return
  }
  savingChange.value = true
  try {
    await createProductChangeRequest({
      productId: Number(changeForm.productId),
      data: {
        after,
        autoSubmit: true,
        submitterName: '商品专员'
      }
    })
    changeDialogVisible.value = false
    Object.assign(changeForm, { productId: '', productName: '', specModel: '', unit: '', status: '' })
    await reload()
    activeTab.value = 'changes'
    ElMessage.success('变更单已创建并提交审批')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '创建变更单失败')
  } finally {
    savingChange.value = false
  }
}

async function openChange(row) {
  changeDetail.value = await getProductChangeRequest(row.id)
  changeDetailVisible.value = true
}

async function approveChange(row) {
  await approveProductChangeRequest(row.id, { approverName: '商品主管' })
  await reload()
  ElMessage.success('变更单已审批通过')
}

async function publishChange(row) {
  await ElMessageBox.confirm(`确认发布变更单 #${row.id}？发布后会写入商品主表并生成版本。`, '发布商品变更', { type: 'warning' })
  await publishProductChangeRequest(row.id, { publisherName: '商品主管' })
  await reload()
  ElMessage.success('变更已发布')
}

async function approveMerge(row) {
  await approveProductMergeTask(row.id, { approverName: '商品主管' })
  await reload()
  ElMessage.success('合并任务已审批')
}

async function executeMerge(row) {
  await ElMessageBox.confirm(`确认执行合并任务 #${row.id}？重复商品会被标记为 merged。`, '执行重复合并', { type: 'warning' })
  await executeProductMergeTask(row.id, { operatorName: '商品主管' })
  await reload()
  ElMessage.success('合并任务已执行')
}

async function ignoreMerge(row) {
  await ignoreProductMergeTask(row.id, { reason: '人工确认不是重复商品' })
  await reload()
  ElMessage.success('已忽略该重复分组')
}

async function createFeedback() {
  savingFeedback.value = true
  try {
    await createProductAiFeedbackSample({
      sampleType: feedbackForm.sampleType,
      sourceType: feedbackForm.sourceType,
      sourceId: feedbackForm.sourceId ? Number(feedbackForm.sourceId) : undefined,
      input: { source: 'manual-governance-page' },
      aiOutput: { suggestion: '待回放评测' },
      humanDecision: { decision: feedbackForm.decision },
      expectedOutput: { decision: feedbackForm.decision },
      isGolden: feedbackForm.isGolden,
      modelVersion: 'manual',
      promptVersion: 'phase4'
    })
    feedbackDialogVisible.value = false
    await reload()
    activeTab.value = 'feedback'
    ElMessage.success('AI 反馈样本已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存反馈样本失败')
  } finally {
    savingFeedback.value = false
  }
}

async function markGolden(row) {
  await markProductAiFeedbackGolden(row.id, { isGolden: true })
  await reload()
  ElMessage.success('已标记为金标样本')
}

async function loadParserJobs() {
  parserJobs.value = await getProductParserJobs({ pageSize: 30 })
}

async function retryParser(row) {
  await retryProductParserJob(row.id)
  await loadParserJobs()
  ElMessage.success('解析任务已重新排队')
}

async function switchParser(row) {
  await switchProductParser(row.id, {
    parserType: row.parserType === 'ocr' ? 'pdf' : 'ocr',
    parserVersion: 'v2'
  })
  await loadParserJobs()
  ElMessage.success('已切换解析器并重新排队')
}

function riskType(level) {
  return { blocker: 'danger', high: 'danger', medium: 'warning', low: 'info' }[level] || 'info'
}

function riskText(level) {
  return { blocker: '阻断', high: '高', medium: '中', low: '低' }[level] || level
}

function issueType(level) {
  return { error: 'danger', warning: 'warning', info: 'info' }[level] || 'info'
}

function issueText(level) {
  return { error: '错误', warning: '警告', info: '提示' }[level] || level
}

function statusText(status) {
  return {
    draft: '草稿',
    pending_approval: '待审批',
    approved: '已审批',
    rejected: '已驳回',
    published: '已发布',
    cancelled: '已取消'
  }[status] || status
}

function mergeStatusText(status) {
  return {
    pending: '待处理',
    approved: '已审批',
    merged: '已合并',
    rejected: '已驳回',
    ignored: '已忽略',
    cancelled: '已取消'
  }[status] || status
}

function parserType(status) {
  return {
    succeeded: 'success',
    warning: 'warning',
    failed: 'danger',
    manual_review: 'warning',
    running: 'primary',
    queued: 'info'
  }[status] || 'info'
}

function parserText(status) {
  return {
    succeeded: '成功',
    warning: '警告',
    failed: '失败',
    manual_review: '人工复核',
    running: '解析中',
    queued: '排队'
  }[status] || status
}
</script>

<style scoped>
.governance-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  color: #172033;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.eyebrow {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
  font-size: 13px;
}

.page-header h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
}

.page-header p {
  margin: 8px 0 0;
  color: #64748b;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

.metric-card {
  min-height: 96px;
  padding: 14px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.metric-card span,
.metric-card small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.metric-card strong {
  display: block;
  margin: 8px 0 6px;
  font-size: 24px;
}

.api-alert {
  margin-top: -4px;
}

.governance-tabs {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px;
}

.panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.panel-head strong,
.panel-head span {
  display: block;
}

.panel-head span {
  margin-top: 4px;
  color: #64748b;
  font-size: 13px;
}

.feedback-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.feedback-summary span {
  padding: 6px 10px;
  color: #334155;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  font-size: 13px;
}

.change-detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.change-fields {
  margin-top: 8px;
}

@media (max-width: 1180px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .page-header {
    flex-direction: column;
  }

  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
