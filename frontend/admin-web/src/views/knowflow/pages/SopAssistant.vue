<template>
  <div>
    <KfPageHeader
      title="SOP 助手"
      description="把流程类问题转换成可执行步骤，并保留负责人、触发条件和执行记录。"
    >
      <el-button :icon="DocumentAdd" @click="templateVisible = true">新建模板</el-button>
      <el-button type="primary" :icon="MagicStick" @click="generateVisible = true">生成 SOP</el-button>
    </KfPageHeader>

    <section class="sop-layout">
      <div class="template-list" :style="{ width: leftWidth + 'px' }">
        <button
          v-for="item in sopTemplates"
          :key="item.id"
          class="template-card"
          :class="{ active: selectedTemplate.id === item.id }"
          @click="selectedTemplate = item"
        >
          <div>
            <strong>{{ item.name }}</strong>
            <span>{{ item.scene }} / {{ item.owner }}</span>
          </div>
          <KfStatusTag :status="item.status" />
        </button>
      </div>
      <div class="resizer" :class="{ dragging: isResizing === 'left' }" @mousedown="startResizeLeft"></div>

      <section class="detail-panel">
        <div class="detail-head">
          <div>
            <span class="eyebrow">{{ selectedTemplate.scene }}</span>
            <h2>{{ selectedTemplate.name }}</h2>
            <p>{{ selectedTemplate.trigger }}</p>
          </div>
          <div class="detail-actions">
            <el-button :icon="EditPen">编辑</el-button>
            <el-button type="primary" :icon="Download">导出执行单</el-button>
          </div>
        </div>

        <div class="meta-grid">
          <div>
            <span>负责人</span>
            <strong>{{ selectedTemplate.owner }}</strong>
          </div>
          <div>
            <span>使用次数</span>
            <strong>{{ selectedTemplate.usage }}</strong>
          </div>
          <div>
            <span>最近更新</span>
            <strong>{{ selectedTemplate.updatedAt }}</strong>
          </div>
        </div>

        <div class="steps-panel">
          <div class="panel-title">
            <h3>执行步骤</h3>
            <span>拖拽排序和审批流会在后续接真实接口</span>
          </div>
          <ol class="steps-list">
            <li v-for="(step, index) in selectedTemplate.steps" :key="step">
              <span>{{ index + 1 }}</span>
              <p>{{ step }}</p>
              <el-tag v-if="index === 2" size="small" type="warning" effect="light">需审批</el-tag>
            </li>
          </ol>
        </div>
      </section>
      <div class="resizer resizer-right" :class="{ dragging: isResizing === 'right' }" @mousedown="startResizeRight"></div>

      <aside class="execution-panel" :style="{ width: rightWidth + 'px' }">
        <div class="panel-title">
          <h3>执行记录</h3>
          <el-tag type="success" effect="light">今日 6 条</el-tag>
        </div>
        <div class="record-list">
          <article v-for="record in records" :key="record.title" class="record-card">
            <strong>{{ record.title }}</strong>
            <span>{{ record.operator }} / {{ record.time }}</span>
            <p>{{ record.result }}</p>
          </article>
        </div>
      </aside>
    </section>

    <el-dialog v-model="generateVisible" title="生成 SOP" width="560px">
      <el-form label-width="92px">
        <el-form-item label="问题描述">
          <el-input
            v-model="sopPrompt"
            type="textarea"
            :rows="4"
            placeholder="例如：客户投诉产品无法使用并要求退款，客服应该怎么处理？"
          />
        </el-form-item>
        <el-form-item label="知识库">
          <el-select v-model="sourceKb" style="width: 100%">
            <el-option label="售后 SOP 库" value="service-sop" />
            <el-option label="产品手册库" value="product" />
            <el-option label="HR 制度库" value="hr" />
          </el-select>
        </el-form-item>
        <el-form-item label="输出格式">
          <el-checkbox-group v-model="outputs">
            <el-checkbox label="执行步骤" />
            <el-checkbox label="升级条件" />
            <el-checkbox label="负责人" />
            <el-checkbox label="引用来源" />
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateVisible = false">取消</el-button>
        <el-button type="primary" @click="handleGenerate">生成预案</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="templateVisible" title="新建 SOP 模板" width="520px">
      <el-form label-width="92px">
        <el-form-item label="模板名称">
          <el-input placeholder="例如：客户投诉升级处理" />
        </el-form-item>
        <el-form-item label="适用场景">
          <el-input placeholder="例如：售后服务" />
        </el-form-item>
        <el-form-item label="触发条件">
          <el-input type="textarea" :rows="3" placeholder="说明什么时候触发该 SOP" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateVisible = false">取消</el-button>
        <el-button type="primary" @click="templateVisible = false">创建模板</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { DocumentAdd, Download, EditPen, MagicStick } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import KfStatusTag from '@/components/knowflow/business/KfStatusTag.vue'
import { sopTemplates } from '@/components/knowflow/mock/knowflow.js'

const selectedTemplate = ref(sopTemplates[0])
const generateVisible = ref(false)
const templateVisible = ref(false)
const sopPrompt = ref('')
const sourceKb = ref('service-sop')
const outputs = ref(['执行步骤', '升级条件', '负责人', '引用来源'])

const records = [
  { title: '退费工单 KF-20260426-018', operator: '陈晓', time: '10:40', result: '主管已审批，等待财务退款' },
  { title: 'E03 报警处理 KF-20260425-044', operator: '周强', time: '昨天 16:30', result: '已复位，补充巡检记录' },
  { title: '入职办理 KF-20260424-011', operator: '林敏', time: '周五', result: '账号权限已开通' }
]

const handleGenerate = () => {
  generateVisible.value = false
  ElMessage.success('已生成 SOP 预案，可继续编辑并保存为模板')
}

const leftWidth = ref(280)
const rightWidth = ref(320)
const isResizing = ref(null)

const startResizeLeft = e => {
  isResizing.value = 'left'
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const startX = e.clientX
  const startW = leftWidth.value
  const onMove = ev => {
    leftWidth.value = Math.max(200, Math.min(400, startW + ev.clientX - startX))
  }
  const onUp = () => {
    isResizing.value = null
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}

const startResizeRight = e => {
  isResizing.value = 'right'
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const startX = e.clientX
  const startW = rightWidth.value
  const onMove = ev => {
    rightWidth.value = Math.max(200, Math.min(480, startW - ev.clientX + startX))
  }
  const onUp = () => {
    isResizing.value = null
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}
</script>

<style scoped>
.sop-layout {
  display: flex;
}

.template-list,
.detail-panel,
.execution-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.template-list {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  gap: 10px;
  padding: 14px;
}

.resizer {
  width: 4px;
  cursor: col-resize;
  flex-shrink: 0;
  background: transparent;
  transition: background 0.15s ease;
}

.resizer:hover,
.resizer.dragging {
  background: #14b8a6;
}

.template-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  width: 100%;
  padding: 14px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.template-card.active {
  background: #ecfeff;
  border-color: #14b8a6;
  box-shadow: inset 3px 0 0 #0f766e;
}

.template-card strong,
.record-card strong {
  display: block;
  color: #172033;
  font-size: 14px;
}

.template-card span,
.record-card span {
  display: block;
  margin-top: 6px;
  color: #64748b;
  font-size: 12px;
}

.detail-panel,
.execution-panel {
  padding: 18px;
}

.execution-panel {
  flex-shrink: 0;
}

.detail-head,
.panel-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
}

h2,
h3 {
  margin: 0;
  color: #172033;
}

h2 {
  margin-top: 6px;
  font-size: 22px;
}

h3 {
  font-size: 16px;
}

.detail-head p,
.panel-title span,
.record-card p {
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.detail-actions {
  display: flex;
  gap: 8px;
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin: 18px 0;
}

.meta-grid div {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.meta-grid span,
.meta-grid strong {
  display: block;
}

.meta-grid span {
  color: #64748b;
  font-size: 12px;
}

.meta-grid strong {
  margin-top: 6px;
  color: #172033;
  font-size: 18px;
}

.steps-panel {
  padding-top: 4px;
}

.steps-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0;
  margin: 16px 0 0;
  list-style: none;
}

.steps-list li {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.steps-list li > span {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  color: #fff;
  font-weight: 700;
  border-radius: 8px;
  background: #0f766e;
}

.steps-list p {
  margin: 0;
  color: #334155;
  line-height: 1.6;
}

.record-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
}

.record-card {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

@media (max-width: 1280px) {
  .execution-panel,
  .resizer-right {
    display: none;
  }
}

@media (max-width: 820px) {
  .sop-layout,
  .meta-grid {
    grid-template-columns: 1fr;
  }

  .detail-head,
  .detail-actions {
    flex-direction: column;
  }
}
</style>
