<template>
  <div>
    <KfPageHeader
      title="工作台"
      description="查看企业知识库使用概况、问答质量和系统健康状态。"
    >
      <el-select v-model="range" class="range-select">
        <el-option label="最近 7 天" value="7d" />
        <el-option label="最近 30 天" value="30d" />
        <el-option label="今天" value="today" />
      </el-select>
      <el-button type="primary" :icon="Download" @click="reportVisible = true">导出健康报告</el-button>
    </KfPageHeader>

    <section class="alert-strip">
      <div>
        <strong>当前有 5 个高优先级问题需要处理</strong>
        <span>优先处理无引用、低评分和入库失败任务，避免员工继续获得不可靠答案。</span>
      </div>
      <el-button type="warning" plain @click="router.push('/knowflow/admin/logs')">进入质检</el-button>
    </section>

    <section class="metrics-grid">
      <KfMetricCard
        v-for="item in dashboardStatsData"
        :key="item.label"
        v-bind="item"
        @click="handleMetricClick(item)"
      />
    </section>

    <section class="dashboard-grid">
      <div class="panel trend-panel">
        <div class="panel-title">
          <h2>问答趋势</h2>
          <span>近 7 天提问量</span>
        </div>
        <div class="bar-chart" aria-label="问答趋势图">
          <div v-for="bar in trendBars" :key="bar.day" class="bar-item">
            <div class="bar-track">
              <div class="bar-fill" :style="{ height: `${bar.value}%` }"></div>
            </div>
            <span>{{ bar.day }}</span>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title">
          <h2>风险队列</h2>
          <span>按影响排序</span>
        </div>
        <div class="risk-list">
          <button
            v-for="risk in riskQueueData"
            :key="risk.id"
            class="risk-item"
            @click="handleRiskClick(risk)"
          >
            <div>
              <strong>{{ risk.title }}</strong>
              <span>{{ risk.description }}</span>
            </div>
            <div class="risk-meta">
              <el-tag :type="risk.level === '高' ? 'danger' : risk.level === '中' ? 'warning' : 'info'" effect="light">
                {{ risk.level }}
              </el-tag>
              <el-button size="small" plain>{{ risk.action }}</el-button>
            </div>
          </button>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title">
          <h2>热门问题 TOP 5</h2>
          <span>点击可发起追问</span>
        </div>
        <div class="question-list">
          <button
            v-for="(item, index) in recentQuestions"
            :key="item.question"
            class="question-item"
            @click="router.push({ path: '/knowflow/chat', query: { q: item.question } })"
          >
            <span>{{ index + 1 }}. {{ item.question }}</span>
            <strong>{{ item.count }} 次</strong>
          </button>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title">
          <h2>最近上传文档</h2>
          <span>解析与索引状态</span>
        </div>
        <div class="doc-list">
          <button
            v-for="doc in documentsData.slice(0, 5)"
            :key="doc.id"
            class="doc-item"
            @click="handleDocumentClick(doc)"
          >
            <div>
              <strong>{{ doc.name }}</strong>
              <span>{{ doc.uploader }} · {{ doc.updatedAt }}</span>
            </div>
            <KfStatusTag :status="doc.status" :progress="doc.progress" />
          </button>
        </div>
      </div>
    </section>

    <section class="ops-grid">
      <div class="panel">
        <div class="panel-title">
          <h2>建议补充</h2>
          <span>由未命中问题生成</span>
        </div>
        <div class="missed-list">
          <div v-for="item in missedQuestionsData" :key="item.question" class="missed-item">
            <span>{{ item.question }}</span>
            <strong>{{ item.suggestion }}</strong>
            <el-button size="small" type="warning" plain @click="openGapTask(item)">创建任务</el-button>
          </div>
        </div>
      </div>

      <div class="panel empty-state-card">
        <div>
          <h2>健康状态良好时的空状态</h2>
          <p>当没有高风险任务时，工作台会展示正向状态和下一步建议，而不是空白区域。</p>
        </div>
        <div class="empty-preview">
          <strong>当前没有高风险任务</strong>
          <span>知识库命中率和入库任务均处于正常范围。</span>
          <el-button size="small" plain>查看问答日志</el-button>
        </div>
      </div>
    </section>

    <el-dialog v-model="reportVisible" title="导出知识库健康报告" width="520px">
      <el-form label-width="96px">
        <el-form-item label="报告类型">
          <el-radio-group v-model="reportForm.type">
            <el-radio label="知识库健康报告" />
            <el-radio label="审计记录" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-select v-model="reportForm.range" style="width: 100%">
            <el-option label="最近 7 天" value="7d" />
            <el-option label="最近 30 天" value="30d" />
          </el-select>
        </el-form-item>
        <el-form-item label="包含内容">
          <el-checkbox-group v-model="reportForm.sections">
            <el-checkbox label="命中率趋势" />
            <el-checkbox label="低质量问答" />
            <el-checkbox label="失败文档" />
            <el-checkbox label="补充建议" />
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" @click="createReport">生成报告</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="failureVisible" title="入库失败详情" width="500px">
      <div class="failure-detail">
        <strong>{{ selectedDocument?.name }}</strong>
        <p>{{ selectedDocument?.error }}</p>
        <div class="failure-actions">
          <el-button plain>重新上传</el-button>
          <el-button type="primary" @click="failureVisible = false">重试解析</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import KfMetricCard from '@/components/knowflow/business/KfMetricCard.vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import KfStatusTag from '@/components/knowflow/business/KfStatusTag.vue'
import { getDashboardOverview } from '@/api/knowflow/knowflow.js'
import {
  dashboardStats,
  documents,
  missedQuestions,
  recentQuestions,
  riskQueue
} from '@/components/knowflow/mock/knowflow.js'

const router = useRouter()
const range = ref('7d')
const dashboardStatsData = ref([...dashboardStats])
const documentsData = ref([...documents])
const riskQueueData = ref([...riskQueue])
const missedQuestionsData = ref([...missedQuestions])
const reportVisible = ref(false)
const failureVisible = ref(false)
const selectedDocument = ref(null)
const reportForm = ref({
  type: '知识库健康报告',
  range: '7d',
  sections: ['命中率趋势', '低质量问答', '失败文档', '补充建议']
})

const trendBars = [
  { day: '周一', value: 62 },
  { day: '周二', value: 78 },
  { day: '周三', value: 54 },
  { day: '周四', value: 86 },
  { day: '周五', value: 72 },
  { day: '周六', value: 38 },
  { day: '周日', value: 45 }
]

const loadDashboard = async () => {
  try {
    const overview = await getDashboardOverview()
    dashboardStatsData.value = overview.stats || dashboardStatsData.value
    documentsData.value = overview.recentDocuments || documentsData.value
    riskQueueData.value = overview.risks || riskQueueData.value
    missedQuestionsData.value = overview.missedQuestions || missedQuestionsData.value
  } catch (error) {
    ElMessage.warning('后端暂不可用，当前展示静态原型数据')
  }
}

const handleMetricClick = (item) => {
  if (item.label === '低评分') {
    router.push({ path: '/knowflow/admin/logs', query: { feedback: 'dislike' } })
  }
}

const handleDocumentClick = (doc) => {
  if (doc.status === 'failed') {
    selectedDocument.value = doc
    failureVisible.value = true
    return
  }
  router.push('/knowflow/kb/product')
}

const handleRiskClick = (risk) => {
  if (risk.id === 'crawl-failed') {
    selectedDocument.value = documentsData.value.find(item => item.status === 'failed')
    failureVisible.value = true
    return
  }
  router.push(risk.target)
}

const openGapTask = (item) => {
  ElMessage.success(`已创建知识补充任务：${item.suggestion}`)
}

const createReport = () => {
  reportVisible.value = false
  ElMessage.success('报告任务已创建，可在报告中心查看进度')
}

onMounted(loadDashboard)
</script>

<style scoped>
.range-select {
  width: 132px;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.alert-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
  padding: 14px 16px;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
}

.alert-strip strong,
.alert-strip span {
  display: block;
}

.alert-strip strong {
  color: #9a3412;
  font-size: 14px;
}

.alert-strip span {
  margin-top: 4px;
  color: #c2410c;
  font-size: 13px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(340px, 0.9fr);
  gap: 18px;
}

.panel {
  padding: 18px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.panel-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.panel-title h2 {
  margin: 0;
  color: #172033;
  font-size: 16px;
}

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

.bar-chart {
  display: flex;
  align-items: flex-end;
  height: 230px;
  gap: 18px;
  padding: 14px 8px 0;
}

.bar-item {
  display: flex;
  flex: 1;
  align-items: center;
  flex-direction: column;
  gap: 10px;
  min-width: 34px;
  color: #64748b;
  font-size: 12px;
}

.bar-track {
  position: relative;
  width: 100%;
  height: 178px;
  overflow: hidden;
  background: #edf2f7;
  border-radius: 8px;
}

.bar-fill {
  position: absolute;
  bottom: 0;
  width: 100%;
  border-radius: 8px 8px 0 0;
  background: linear-gradient(180deg, #14b8a6, #0f766e);
}

.health-list,
.risk-list,
.question-list,
.doc-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.health-item,
.risk-item,
.question-item,
.doc-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 12px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.health-item:hover,
.risk-item:hover,
.question-item:hover,
.doc-item:hover {
  border-color: #14b8a6;
}

.health-item strong,
.risk-item strong,
.doc-item strong {
  display: block;
  color: #172033;
  font-size: 14px;
}

.health-item span,
.risk-item span,
.doc-item span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.health-meta {
  display: flex;
  gap: 12px;
  align-items: center;
}

.risk-meta {
  display: flex;
  flex-shrink: 0;
  gap: 8px;
  align-items: center;
}

.question-item span {
  color: #334155;
  font-size: 14px;
}

.question-item strong {
  color: #0f766e;
  font-size: 13px;
}

.ops-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 18px;
  margin-top: 18px;
}

.missed-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.missed-item {
  display: grid;
  gap: 8px;
  padding: 14px;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
}

.missed-item span {
  display: block;
  color: #9a3412;
  font-size: 14px;
}

.missed-item strong {
  display: block;
  color: #c2410c;
  font-size: 13px;
}

.empty-state-card {
  display: grid;
  gap: 14px;
}

.empty-state-card h2 {
  margin: 0 0 8px;
  font-size: 16px;
}

.empty-state-card p {
  margin: 0;
  color: #64748b;
  line-height: 1.6;
}

.empty-preview {
  display: grid;
  justify-items: center;
  gap: 10px;
  padding: 24px;
  text-align: center;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.empty-preview span {
  color: #64748b;
  font-size: 13px;
}

.failure-detail p {
  color: #b91c1c;
  line-height: 1.7;
}

.failure-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}

@media (max-width: 1180px) {
  .metrics-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .ops-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .metrics-grid,
  .missed-list {
    grid-template-columns: 1fr;
  }
}
</style>
