<template>
  <div class="item-import-workbench">
    <!-- 状态 A：空闲态 -->
    <div v-if="phase === 'idle'" class="phase-panel idle-phase">
      <!-- 品牌与介绍（上） -->
      <div class="welcome-header">
        <div class="robot-avatar">🤖</div>
        <h2>✨ 智能商品助手 ✨</h2>
        <p>"您的全能商品管家，支持自然语言对话与文档智能解析"</p>
      </div>

      <!-- 核心能力与示例（中） -->
      <div class="features-section">
        <div class="section-title">💡 核心能力</div>
        <div class="features-grid">
          <div class="feature-card">
            <div class="feature-icon">📄</div>
            <h4>文档智能解析</h4>
            <p>支持 PDF/PPT/Word，AI一键提取商品基础档案</p>
          </div>
          <div class="feature-card">
            <div class="feature-icon">🛠️</div>
            <h4>自动校验与纠错</h4>
            <p>自动识别价格、规格等数据异常，并提供修正建议</p>
          </div>
          <div class="feature-card">
            <div class="feature-icon">🔍</div>
            <h4>智能查询与问答</h4>
            <p>无需复杂筛选，用自然语言直接查商品、对参数</p>
          </div>
        </div>
      </div>

      <div class="examples-section">
        <div class="section-title">💬 您可以这样问我（点击快捷发送）：</div>
        <div class="examples-list">
          <div class="example-item" @click="handleExampleClick('帮我解析这份新品宣传册，并提取里面的商品信息')">
            👉 "帮我解析这份 [新品宣传册.pdf]，并提取里面的商品信息"
          </div>
          <div class="example-item" @click="handleExampleClick('检查一下今天刚录入的商品，看看有没有必填字段遗漏？')">
            👉 "检查一下今天刚录入的商品，看看有没有必填字段遗漏？"
          </div>
          <div class="example-item" @click="handleExampleClick('帮我对比一下【商品A】和【商品B】的核心参数差异')">
            👉 "帮我对比一下【商品A】和【商品B】的核心参数差异"
          </div>
        </div>
      </div>

      <!-- 交互与快捷操作（下） -->
      <div class="interaction-section">
        <div class="file-action-bar" @drop.prevent="handleDrop" @dragover.prevent>
          <el-button :icon="Paperclip" class="upload-btn" @click="$emit('trigger-upload')">上传文件</el-button>
          <el-button plain :icon="Download" @click="$emit('trigger-upload')">标准导入商品</el-button>
          <el-button plain :icon="Goods" @click="$emit('view-products')">查看商品列表</el-button>
        </div>
      </div>
    </div>

    <div v-else-if="phase === 'mapping'" class="phase-panel mapping-phase">
      <div class="phase-header">
        <div>
          <span class="eyebrow">字段映射</span>
          <h3>源文件列 → ERP 字段</h3>
        </div>
        <el-tag type="info">{{ mappings.length }} 列已识别</el-tag>
      </div>

      <el-alert
        v-if="aiMappingCount > 0"
        :title="`AI 已为 ${aiMappingCount} 列推荐映射，高置信度 ${aiHighConfidenceCount} 列`"
        type="success"
        :closable="false"
        show-icon
        class="ai-mapping-alert"
      />

      <el-table :data="mappings" size="small" border class="mapping-table">
        <el-table-column prop="sourceColumn" label="源文件列" min-width="140" />
        <el-table-column label="ERP 字段" min-width="180">
          <template #default="{ row }">
            <el-select
              v-model="row.targetField"
              placeholder="请选择或忽略"
              size="small"
              clearable
              @change="val => handleMappingChange(row.id, val)"
            >
              <el-option label="忽略该列" value="" />
              <el-option
                v-for="opt in fieldOptions"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
              />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="置信度" width="100">
          <template #default="{ row }">
            <el-tag :type="confidenceType(row.confidence)" size="small">
              {{ row.confidence || 0 }}%
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="AI 建议" min-width="180">
          <template #default="{ row }">
            <div v-if="row.aiConfidence != null" class="ai-cell">
              <el-tag :type="confidenceType(row.aiConfidence)" size="small">{{ row.aiConfidence }}%</el-tag>
              <span>{{ row.aiReason || '已生成 AI 映射建议' }}</span>
            </div>
            <span v-else class="muted">未生成</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.targetField ? 'success' : 'info'" size="small">
              {{ row.targetField ? '已映射' : '未映射' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div class="phase-actions">
        <el-button plain @click="$emit('reset-mapping')">重新识别</el-button>
        <el-button type="primary" :loading="loading" @click="$emit('next')">
          保存映射并下一步
        </el-button>
      </div>
    </div>

    <!-- 状态 B-2：商品校验 -->
    <div v-else-if="phase === 'validating'" class="phase-panel validating-phase">
      <div class="error-summary" v-if="errorCount > 0">
        <el-alert
          :title="`阻断错误：${errorCount} 条，警告：${warningCount} 条`"
          type="error"
          :closable="false"
          show-icon
        />
      </div>
      <div class="error-summary" v-else-if="draftRows.length > 0">
        <el-alert title="校验通过，无阻断错误" type="success" :closable="false" show-icon />
      </div>
      <el-alert
        v-if="aiFixableCount > 0"
        :title="`AI 已为 ${aiFixableCount} 个错误生成修复方案，可一键修复 ${aiAutoFixableCount} 个`"
        type="warning"
        :closable="false"
        show-icon
        class="ai-fix-alert"
      />
      <el-alert
        v-if="dedupCount > 0"
        :title="`AI 语义判重发现 ${dedupCount} 行疑似重复，请确认是更新、合并还是保持新建`"
        type="warning"
        :closable="false"
        show-icon
        class="ai-fix-alert"
      />
      <section v-if="dedupCandidates.length" class="dedup-panel">
        <div class="dedup-panel-head">
          <div>
            <span class="eyebrow">生产级判重</span>
            <strong>候选对比与人工决策</strong>
          </div>
          <el-tag type="warning">{{ pendingDedupCandidateCount }} 个待处理候选</el-tag>
        </div>
        <el-table :data="dedupCandidates" size="small" border max-height="260">
          <el-table-column prop="rowId" label="草稿行" width="90" />
          <el-table-column label="候选对象" min-width="190">
            <template #default="{ row }">
              <div class="candidate-main">
                <strong>{{ row.candidateProductCode || `本批行 #${row.candidateRowId}` }}</strong>
                <span>{{ row.candidateProductName || '同批草稿行' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="风险" width="105">
            <template #default="{ row }">
              <el-tag :type="riskType(row.riskLevel)" size="small">
                {{ riskText(row.riskLevel) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="得分" width="90">
            <template #default="{ row }">
              <strong>{{ row.totalScore || 0 }}%</strong>
            </template>
          </el-table-column>
          <el-table-column prop="aiReason" label="判重说明" min-width="240" show-overflow-tooltip />
          <el-table-column label="人工决策" width="310" fixed="right">
            <template #default="{ row }">
              <div v-if="row.decisionStatus === 'pending'" class="decision-actions">
                <el-button
                  v-if="row.candidateProductId"
                  link
                  type="primary"
                  @click="$emit('dedup-decision', { candidateId: row.id, rowId: row.rowId, decisionType: 'update_existing', targetProductId: row.candidateProductId })"
                >
                  更新已有
                </el-button>
                <el-button
                  v-if="row.candidateRowId"
                  link
                  type="primary"
                  @click="$emit('dedup-decision', { candidateId: row.id, rowId: row.rowId, decisionType: 'merge_batch', targetRowId: row.candidateRowId })"
                >
                  合并本批
                </el-button>
                <el-button link type="success" @click="$emit('dedup-decision', { candidateId: row.id, rowId: row.rowId, decisionType: 'create_new' })">
                  新建
                </el-button>
                <el-button link @click="$emit('dedup-decision', { candidateId: row.id, rowId: row.rowId, decisionType: 'not_duplicate' })">
                  非重复
                </el-button>
                <el-button link type="danger" @click="$emit('dedup-decision', { candidateId: row.id, rowId: row.rowId, decisionType: 'skip' })">
                  跳过
                </el-button>
              </div>
              <el-tag v-else type="info" size="small">{{ decisionText(row.decisionStatus) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </section>
      <el-alert
        v-if="cleanupCount > 0"
        :title="`AI 已清洗 ${cleanupCount} 行单位、币种、规格、类型或分类，可按行还原`"
        type="success"
        :closable="false"
        show-icon
        class="ai-fix-alert"
      />

      <el-table
        :data="draftRows"
        size="small"
        border
        :row-class-name="rowClassName"
        class="draft-table"
      >
        <el-table-column type="index" label="行号" width="60" />
        <el-table-column prop="productCode" label="商品编码" min-width="120" />
        <el-table-column prop="productName" label="商品名称" min-width="140" />
        <el-table-column prop="productType" label="类型" width="90" />
        <el-table-column prop="specModel" label="规格型号" min-width="140" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column label="AI 清洗" min-width="130">
          <template #default="{ row }">
            <el-button v-if="row.aiNormalizedJson" link type="primary" @click="$emit('restore-cleanup', { rowId: row.id })">
              查看/还原
            </el-button>
            <span v-else class="muted">未清洗</span>
          </template>
        </el-table-column>
        <el-table-column label="语义判重" min-width="170">
          <template #default="{ row }">
            <div v-if="row.aiDedupStatus === 'suspect'" class="ai-cell">
              <el-tag type="warning" size="small">{{ row.aiDedupScore || 0 }}%</el-tag>
              <span>{{ row.aiDedupReason || '疑似重复商品' }}</span>
            </div>
            <span v-else class="muted">未命中</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="rowStatusType(row)" size="small">
              {{ rowStatusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$emit('edit-row', row)">修正</el-button>
            <el-button
              v-if="firstFix(row)"
              link
              type="success"
              @click="$emit('apply-fix', firstFix(row))"
            >
              AI修复
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="phase-actions">
        <el-button plain :loading="loading" @click="$emit('re-validate')">重新校验</el-button>
        <el-button plain :loading="loading" @click="$emit('run-cleanup')">AI清洗</el-button>
        <el-button plain :loading="loading" @click="$emit('run-dedup')">语义判重</el-button>
        <el-button
          type="primary"
          :disabled="errorCount > 0"
          :loading="loading"
          @click="$emit('next')"
        >
          下一步：确认导入
        </el-button>
      </div>
    </div>

    <!-- 状态 C：人工确认 -->
    <div v-else-if="phase === 'confirming'" class="phase-panel confirming-phase">
      <div class="phase-header">
        <div>
          <span class="eyebrow">人工确认</span>
          <h3>确认导入影响范围</h3>
        </div>
      </div>

      <div class="impact-grid">
        <div class="impact-card success">
          <span>新增商品</span>
          <strong>{{ task.newCount || 0 }}</strong>
          <small>写入 product 表</small>
        </div>
        <div class="impact-card warning">
          <span>更新商品</span>
          <strong>{{ task.updateCount || 0 }}</strong>
          <small>按编码匹配更新</small>
        </div>
        <div class="impact-card info">
          <span>跳过</span>
          <strong>{{ task.skipCount || 0 }}</strong>
          <small>错误行不导入</small>
        </div>
        <div class="impact-card danger" v-if="task.errorRows > 0">
          <span>错误行</span>
          <strong>{{ task.errorRows || 0 }}</strong>
          <small>需修正后重新导入</small>
        </div>
      </div>

      <div class="confirm-notice">
        <el-alert
          title="确认后将正式写入商品主表"
          description="该操作不可撤销，请仔细核对影响范围。"
          type="warning"
          :closable="false"
          show-icon
        />
      </div>

      <div class="phase-actions">
        <el-button plain @click="$emit('back')">返回修正</el-button>
        <el-button type="primary" :loading="loading" @click="$emit('confirm-import')">
          确认写入商品库
        </el-button>
      </div>
    </div>

    <!-- 状态 D：导入完成 -->
    <div v-else-if="phase === 'completed'" class="phase-panel completed-phase">
      <div class="result-header">
        <el-icon :size="48" color="#67c23a"><Circle-check-filled /></el-icon>
        <h3>导入完成</h3>
        <p>成功写入 {{ task.importedCount || 0 }} 条商品到 product 主表</p>
      </div>

      <div class="result-stats" v-if="task.failedCount > 0">
        <el-alert
          :title="`失败 ${task.failedCount} 条，可下载修正后重新导入`"
          type="warning"
          :closable="false"
          show-icon
        />
      </div>

      <div class="phase-actions">
        <el-button plain @click="$emit('download-failed')">下载失败行</el-button>
        <el-button type="primary" :icon="Goods" @click="$emit('view-products')">
          查看商品资料
        </el-button>
        <el-button plain :icon="Plus" @click="$emit('new-task')">开始新导入</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Plus, Goods, CircleCheckFilled, Paperclip, Download } from '@element-plus/icons-vue'

const props = defineProps({
  overview: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  fieldOptions: { type: Array, default: () => [] },
  stepIndex: { type: Number, default: -1 }
})

const emit = defineEmits([
  'trigger-upload',
  'view-products',
  'save-mapping',
  'reset-mapping',
  're-validate',
  'next',
  'back',
  'confirm-import',
  'edit-row',
  'apply-fix',
  'run-dedup',
  'dedup-decision',
  'run-cleanup',
  'restore-cleanup',
  'download-failed',
  'new-task',
  'send-message'
])

const promptText = ref('')

function handleExampleClick(text) {
  promptText.value = text
  sendPrompt()
}

function sendPrompt() {
  if (!promptText.value.trim()) return
  emit('send-message', promptText.value)
  promptText.value = ''
}

const task = computed(() => props.overview?.task || {})
const mappings = computed(() => props.overview?.mappings || [])
const draftRows = computed(() => props.overview?.rows || [])
const errors = computed(() => props.overview?.errors || [])
const dedupCandidates = computed(() => props.overview?.dedupCandidates || [])

const errorCount = computed(() =>
  errors.value.filter(e => e.errorLevel === 'error').length
)
const warningCount = computed(() =>
  errors.value.filter(e => e.errorLevel === 'warning').length
)

const aiMappingCount = computed(() =>
  mappings.value.filter(m => m.aiConfidence != null).length
)
const aiHighConfidenceCount = computed(() =>
  mappings.value.filter(m => m.aiConfidence != null && m.aiConfidence >= 85).length
)
const aiFixableCount = computed(() =>
  errors.value.filter(e => e.fixActionType != null).length
)
const aiAutoFixableCount = computed(() =>
  errors.value.filter(e => e.autoFixable === true).length
)
const dedupCount = computed(() =>
  draftRows.value.filter(row => row.aiDedupStatus === 'suspect').length
)
const pendingDedupCandidateCount = computed(() =>
  dedupCandidates.value.filter(candidate => candidate.decisionStatus === 'pending').length
)
const cleanupCount = computed(() =>
  draftRows.value.filter(row => row.aiNormalizedJson).length
)
const errorsByRow = computed(() => {
  const result = new Map()
  errors.value.forEach(error => {
    if (!result.has(error.rowId)) result.set(error.rowId, [])
    result.get(error.rowId).push(error)
  })
  return result
})

// 根据步骤索引或任务状态计算当前阶段
const phase = computed(() => {
  const t = task.value
  if (t.id) return phaseFromTask(t)

  if (props.stepIndex >= 0) {
    const map = ['idle', 'mapping', 'validating', 'completed']
    return map[props.stepIndex] || 'idle'
  }

  return 'idle'
})

function phaseFromTask(t) {
  if (t.status === 'imported' || t.status === 'completed') return 'completed'
  if (t.status === 'confirmed') return 'confirming'
  if (t.status === 'validated' || t.currentStep === 'confirm') return 'confirming'
  if (t.currentStep === 'validate' || (t.totalRows > 0 && t.status !== 'mapping')) return 'validating'
  if (t.currentStep === 'mapping' || t.status === 'mapping' || t.status === 'parsing') return 'mapping'
  return 'idle'
}

function confidenceType(val) {
  const v = val || 0
  if (v >= 90) return 'success'
  if (v >= 70) return 'warning'
  return 'danger'
}

function rowStatusType(row) {
  if (row.rowStatus === 'error' || row.errorSummary) return 'danger'
  if (row.rowStatus === 'warning') return 'warning'
  if (row.rowStatus === 'skipped' || row.importAction === 'skip') return 'info'
  return 'success'
}

function rowStatusText(row) {
  if (row.rowStatus === 'error' || row.errorSummary) return '错误'
  if (row.rowStatus === 'warning') return '警告'
  if (row.rowStatus === 'skipped' || row.importAction === 'skip') return '跳过'
  return '正常'
}

function rowClassName({ row }) {
  if (row.rowStatus === 'error' || row.errorSummary) return 'error-row'
  if (row.rowStatus === 'warning' || row.aiDedupStatus === 'suspect') return 'warning-row'
  return ''
}

function firstFix(row) {
  return (errorsByRow.value.get(row.id) || []).find(error => error.fixActionType && !error.resolved)
}

function handleDrop(event) {
  const files = event.dataTransfer.files
  if (files.length > 0) {
    emit('trigger-upload')
  }
}

function handleMappingChange(mappingId, targetField) {
  emit('save-mapping', { mappingId, targetField })
}

function riskType(riskLevel) {
  if (riskLevel === 'blocker' || riskLevel === 'high') return 'danger'
  if (riskLevel === 'medium') return 'warning'
  return 'info'
}

function riskText(riskLevel) {
  return {
    blocker: '阻断',
    high: '高风险',
    medium: '疑似',
    low: '低风险'
  }[riskLevel] || '待判断'
}

function decisionText(status) {
  return {
    accepted_duplicate: '已按重复处理',
    rejected_duplicate: '已放行新建',
    ignored: '已忽略/跳过'
  }[status] || status
}
</script>

<style scoped>
.item-import-workbench {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 各阶段面板 */
.phase-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ai-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.ai-cell span:last-child {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.muted {
  color: #94a3b8;
}

.phase-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.phase-header h3 {
  margin: 4px 0 0;
  font-size: 18px;
  color: #0f172a;
}

.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
}

/* ??? - ???? */
.idle-phase {
  padding: 32px 40px;
  align-items: center;
  text-align: center;
  gap: 32px;
}

.welcome-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.robot-avatar {
  font-size: 48px;
  line-height: 1;
}

.welcome-header h2 {
  margin: 0;
  font-size: 24px;
  color: #0f172a;
}

.welcome-header p {
  margin: 0;
  color: #64748b;
  font-size: 14px;
}

.features-section {
  width: 100%;
  max-width: 800px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 16px;
  text-align: left;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.feature-card {
  padding: 20px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  text-align: left;
  transition: transform 0.2s;
}

.feature-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}

.feature-icon {
  font-size: 24px;
  margin-bottom: 12px;
}

.feature-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
  color: #0f172a;
}

.feature-card p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.5;
}

.examples-section {
  width: 100%;
  max-width: 800px;
}

.examples-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.example-item {
  padding: 12px 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  text-align: left;
  color: #475569;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.example-item:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
  color: #0f766e;
}

.interaction-section {
  width: 100%;
  max-width: 800px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.file-action-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 12px;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.upload-btn {
  color: #0f766e;
  border-color: #99f6e4;
}

/* 映射表格 */
.mapping-table :deep(.el-select) {
  width: 100%;
}

/* 校验表格 */
.draft-table :deep(.error-row) {
  background-color: #fef2f2;
}

.draft-table :deep(.warning-row) {
  background-color: #fffbeb;
}

/* 人工确认 - 影响范围卡片 */
.impact-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.impact-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 20px;
  border-radius: 8px;
  text-align: center;
}

.impact-card span {
  font-size: 13px;
  color: #64748b;
}

.impact-card strong {
  font-size: 32px;
  color: #0f172a;
}

.impact-card small {
  font-size: 12px;
  color: #94a3b8;
}

.impact-card.success {
  background: #ecfdf5;
  border: 1px solid #99f6e4;
}

.impact-card.warning {
  background: #fffbeb;
  border: 1px solid #fde68a;
}

.impact-card.info {
  background: #eff6ff;
  border: 1px solid #bfdbfe;
}

.impact-card.danger {
  background: #fef2f2;
  border: 1px solid #fecaca;
}

/* 完成态 */
.result-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 32px 0;
}

.result-header h3 {
  margin: 0;
  font-size: 22px;
  color: #0f172a;
}

.result-header p {
  margin: 0;
  color: #64748b;
}

/* 操作按钮区 */
.phase-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px solid #e2e8f0;
}

.error-summary,
.confirm-notice,
.result-stats {
  margin-bottom: 4px;
}

.ai-mapping-alert,
.ai-fix-alert {
  margin: 8px 0 12px;
}

.dedup-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
}

.dedup-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dedup-panel-head strong,
.candidate-main strong,
.candidate-main span {
  display: block;
}

.candidate-main span {
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
}

.decision-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

@media (max-width: 1100px) {
  .impact-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
