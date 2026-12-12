<template>
  <div>
    <KfPageHeader
      title="问答日志"
      description="追踪用户问题、答案质量、引用来源和反馈结果，把低质量问答转成知识库优化任务。"
    >
      <el-button :icon="Download">导出 CSV</el-button>
      <el-button type="primary" :icon="Tickets" @click="taskVisible = true">生成优化任务</el-button>
    </KfPageHeader>

    <section class="log-toolbar">
      <el-input v-model="keyword" placeholder="搜索问题、用户或知识库" :prefix-icon="Search" clearable />
      <el-select v-model="quality" placeholder="质量">
        <el-option label="全部质量" value="all" />
        <el-option label="有用" value="有用" />
        <el-option label="无用" value="无用" />
        <el-option label="未命中" value="未命中" />
      </el-select>
      <el-select v-model="risk" placeholder="风险">
        <el-option label="全部风险" value="all" />
        <el-option label="高" value="高" />
        <el-option label="中" value="中" />
        <el-option label="低" value="低" />
      </el-select>
    </section>

    <section class="logs-layout">
      <div class="table-panel">
        <el-table :data="filteredLogs" class="logs-table" @row-click="openDetail">
          <el-table-column prop="question" label="问题" min-width="260">
            <template #default="{ row }">
              <div class="question-cell">
                <strong>{{ row.question }}</strong>
                <span>{{ row.time }} / {{ row.latency }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="knowledgeBase" label="知识库" width="140" />
          <el-table-column prop="user" label="用户" width="120">
            <template #default="{ row }">
              <div class="user-cell">
                <strong>{{ row.user }}</strong>
                <span>{{ row.role }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="质量" width="110">
            <template #default="{ row }">
              <el-tag :type="qualityType(row.answerQuality)" effect="light">{{ row.answerQuality }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="citations" label="引用" width="80" />
          <el-table-column label="风险" width="90">
            <template #default="{ row }">
              <el-tag :type="riskType(row.risk)" effect="light">{{ row.risk }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="openDetail(row)">查看</el-button>
              <el-button link @click.stop="openTask(row)">创建任务</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <aside class="detail-panel">
        <div class="detail-head">
          <h2>日志详情</h2>
          <el-tag :type="qualityType(selectedLog.answerQuality)" effect="light">{{ selectedLog.answerQuality }}</el-tag>
        </div>
        <div class="detail-block">
          <span>用户问题</span>
          <p>{{ selectedLog.question }}</p>
        </div>
        <div class="detail-grid">
          <div>
            <span>知识库</span>
            <strong>{{ selectedLog.knowledgeBase }}</strong>
          </div>
          <div>
            <span>引用数</span>
            <strong>{{ selectedLog.citations }}</strong>
          </div>
          <div>
            <span>耗时</span>
            <strong>{{ selectedLog.latency }}</strong>
          </div>
          <div>
            <span>风险</span>
            <strong>{{ selectedLog.risk }}</strong>
          </div>
        </div>
        <div class="detail-block">
          <span>处理建议</span>
          <p>{{ suggestion }}</p>
        </div>
        <div class="detail-actions">
          <el-button :icon="ChatDotRound">追问测试</el-button>
          <el-button type="primary" :icon="Flag" @click="openTask(selectedLog)">转为优化任务</el-button>
        </div>
      </aside>
    </section>

    <section class="task-panel">
      <div class="task-head">
        <div>
          <h2>知识质量任务</h2>
          <p>把低评分、未命中和引用异常转成可分派、可复测的处理任务。</p>
        </div>
        <el-button plain @click="taskVisible = true">批量创建任务</el-button>
      </div>
      <div class="task-list">
        <article v-for="task in qualityTaskList" :key="task.id" class="quality-task">
          <div>
            <strong>{{ task.title }}</strong>
            <span>来源：{{ task.source }}</span>
          </div>
          <div class="task-meta">
            <el-tag :type="task.priority === '高' ? 'danger' : 'warning'" effect="light">{{ task.priority }}</el-tag>
            <span>{{ task.owner }}</span>
            <strong>{{ task.status }}</strong>
          </div>
        </article>
      </div>
    </section>

    <el-drawer v-model="detailVisible" title="问答详情" size="480px">
      <div class="drawer-detail">
        <section>
          <span>问题</span>
          <p>{{ selectedLog.question }}</p>
        </section>
        <section>
          <span>回答摘要</span>
          <p>{{ selectedLog.answerQuality === '未命中' ? '当前回答缺少可用来源，建议补充对应制度文档。' : '回答已生成，但需要复核引用来源和用户反馈。' }}</p>
        </section>
        <div class="drawer-grid">
          <div><span>用户</span><strong>{{ selectedLog.user }} / {{ selectedLog.role }}</strong></div>
          <div><span>知识库</span><strong>{{ selectedLog.knowledgeBase }}</strong></div>
          <div><span>引用</span><strong>{{ selectedLog.citations }} 条</strong></div>
          <div><span>风险</span><strong>{{ selectedLog.risk }}</strong></div>
        </div>
        <section>
          <span>处理建议</span>
          <p>{{ suggestion }}</p>
        </section>
        <section class="drawer-citations">
          <span>当时引用</span>
          <div v-if="selectedLog.citations">
            <p>引用 1：售后处理流程.docx，第 3 页，相关度 0.91。</p>
            <p>引用 2：退费制度.pdf，第 8 页，相关度 0.86。</p>
          </div>
          <p v-else>没有引用来源。建议创建知识补充任务。</p>
        </section>
        <div class="drawer-actions">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button plain>重新测试</el-button>
          <el-button type="primary" @click="openTask(selectedLog)">创建补充任务</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="taskVisible" title="生成知识库优化任务" width="520px">
      <el-form label-width="96px">
        <el-form-item label="任务来源">
          <el-input :value="taskSourceText" disabled />
        </el-form-item>
        <el-form-item label="目标知识库">
          <el-select v-model="taskForm.kb" style="width: 100%">
            <el-option label="HR 制度库" value="HR 制度库" />
            <el-option label="售后 SOP 库" value="售后 SOP 库" />
            <el-option label="财务制度库" value="财务制度库" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责人">
          <el-select v-model="taskForm.owner" style="width: 100%" placeholder="选择负责人">
            <el-option label="知识库管理员 / 张三" value="zhangsan" />
            <el-option label="客服主管 / 李四" value="lisi" />
            <el-option label="HR 管理员 / 王五" value="wangwu" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="taskForm.priority" style="width: 100%">
            <el-option label="高" value="高" />
            <el-option label="中" value="中" />
            <el-option label="低" value="低" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理动作">
          <el-checkbox-group v-model="taskActions">
            <el-checkbox label="补充文档" />
            <el-checkbox label="重建索引" />
            <el-checkbox label="人工复核答案" />
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="任务说明">
          <el-input v-model="taskForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="taskVisible = false">取消</el-button>
        <el-button type="primary" @click="submitTask">创建任务</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Download, Flag, Search, Tickets } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { createQualityTask, getQaLogs, getQualityTasks } from '@/api/knowflow/knowflow.js'
import { qaLogs as mockQaLogs, qualityTasks as mockQualityTasks } from '@/components/knowflow/mock/knowflow.js'

const keyword = ref('')
const quality = ref('all')
const risk = ref('all')
const qaLogList = ref([...mockQaLogs])
const qualityTaskList = ref([...mockQualityTasks])
const selectedLog = ref(mockQaLogs[0])
const detailVisible = ref(false)
const taskVisible = ref(false)
const taskActions = ref(['补充文档', '人工复核答案'])
const taskForm = ref({
  kb: 'HR 制度库',
  owner: 'wangwu',
  priority: '高',
  description: '建议补充对应制度文档，重建索引后复测同类问题。'
})

const filteredLogs = computed(() => {
  const text = keyword.value.trim()
  return qaLogList.value
    .filter(item => quality.value === 'all' || item.answerQuality === quality.value)
    .filter(item => risk.value === 'all' || item.risk === risk.value)
    .filter(item => !text || `${item.question}${item.user}${item.knowledgeBase}`.includes(text))
})

const suggestion = computed(() => {
  if (selectedLog.value.answerQuality === '未命中') return '建议补充对应制度文档，并在知识库详情页重建索引。'
  if (selectedLog.value.answerQuality === '无用') return '建议人工复核引用来源，确认分段是否过短或召回范围过宽。'
  return '答案质量正常，可作为后续问答样例沉淀。'
})

const taskSourceText = computed(() => {
  if (!selectedLog.value) return '低评分、未命中和高风险问答'
  return selectedLog.value.question
})

const qualityType = (value) => {
  if (value === '有用') return 'success'
  if (value === '无用') return 'danger'
  return 'warning'
}

const riskType = (value) => {
  if (value === '高') return 'danger'
  if (value === '中') return 'warning'
  return 'success'
}

const openDetail = (row) => {
  selectedLog.value = row
  detailVisible.value = true
}

const openTask = (row) => {
  selectedLog.value = row
  taskForm.value.kb = row.knowledgeBase
  taskForm.value.priority = row.risk === '高' ? '高' : '中'
  taskVisible.value = true
}

const submitTask = () => {
  createQualityTask({
    title: taskForm.value.description,
    source: selectedLog.value.question,
    owner: taskForm.value.owner,
    priority: taskForm.value.priority
  })
    .then(task => {
      qualityTaskList.value = [task, ...qualityTaskList.value]
      taskVisible.value = false
      ElMessage.success('知识库优化任务已创建，可分派给负责人处理')
    })
    .catch(() => {
      taskVisible.value = false
      ElMessage.warning('后端暂不可用，当前展示静态原型流程')
    })
}

const loadLogs = async () => {
  try {
    const [logs, tasks] = await Promise.all([
      getQaLogs(),
      getQualityTasks()
    ])
    qaLogList.value = logs
    qualityTaskList.value = tasks
    selectedLog.value = logs[0] || selectedLog.value
  } catch (error) {
    ElMessage.warning('后端暂不可用，当前展示静态原型数据')
  }
}

onMounted(loadLogs)
</script>

<style scoped>
.log-toolbar {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) 160px 160px;
  gap: 12px;
  margin-bottom: 18px;
}

.logs-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 18px;
}

.table-panel,
.detail-panel,
.task-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.table-panel {
  padding: 12px;
}

.logs-table {
  width: 100%;
}

.question-cell strong,
.question-cell span,
.user-cell strong,
.user-cell span {
  display: block;
}

.question-cell strong,
.user-cell strong {
  color: #172033;
}

.question-cell span,
.user-cell span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.detail-panel {
  padding: 18px;
}

.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

h2 {
  margin: 0;
  color: #172033;
  font-size: 18px;
}

.detail-block {
  padding: 14px;
  margin-bottom: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.detail-block span,
.detail-grid span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.detail-block p {
  margin: 8px 0 0;
  color: #334155;
  line-height: 1.7;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 14px;
}

.detail-grid div {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.detail-grid strong {
  display: block;
  margin-top: 6px;
  color: #172033;
}

.detail-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.task-panel {
  padding: 18px;
  margin-top: 18px;
}

.task-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.task-head h2 {
  margin-bottom: 6px;
}

.task-head p {
  margin: 0;
  color: #64748b;
  font-size: 13px;
}

.task-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.quality-task {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.quality-task strong,
.quality-task span {
  display: block;
}

.quality-task span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.task-meta {
  display: grid;
  justify-items: end;
  gap: 6px;
}

.drawer-detail {
  display: grid;
  gap: 14px;
}

.drawer-detail section,
.drawer-grid div {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.drawer-detail span,
.drawer-grid span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.drawer-detail p {
  margin: 8px 0 0;
  color: #334155;
  line-height: 1.7;
}

.drawer-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.drawer-grid strong {
  display: block;
  margin-top: 6px;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1080px) {
  .log-toolbar,
  .logs-layout,
  .task-list {
    grid-template-columns: 1fr;
  }
}
</style>
