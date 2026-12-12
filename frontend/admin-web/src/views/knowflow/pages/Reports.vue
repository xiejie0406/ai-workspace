<template>
  <div>
    <KfPageHeader
      title="报告中心"
      description="集中管理问答报告、客户问题汇总和 SOP 执行清单，支持生成、预览和导出。"
    >
      <el-button :icon="Refresh" @click="ElMessage.success('报告状态已刷新')">刷新状态</el-button>
      <el-button type="primary" :icon="DocumentAdd" @click="createVisible = true">生成报告</el-button>
    </KfPageHeader>

    <section class="report-summary">
      <div>
        <span>本周报告</span>
        <strong>18</strong>
        <small>较上周 +4</small>
      </div>
      <div>
        <span>低评分复盘</span>
        <strong>6</strong>
        <small>待业务确认</small>
      </div>
      <div>
        <span>SOP 执行单</span>
        <strong>42</strong>
        <small>完成率 93%</small>
      </div>
      <div>
        <span>平均生成耗时</span>
        <strong>38s</strong>
        <small>PDF + 引用来源</small>
      </div>
    </section>

    <section class="report-layout">
      <div class="report-list">
        <article
          v-for="report in reportCards"
          :key="report.id"
          class="report-card"
          :class="{ active: selectedReport.id === report.id }"
          @click="selectedReport = report"
        >
          <div class="report-card-head">
            <div>
              <strong>{{ report.name }}</strong>
              <span>{{ report.type }} / {{ report.range }}</span>
            </div>
            <KfStatusTag :status="report.status" :progress="62" />
          </div>
          <p>{{ report.summary }}</p>
          <div class="report-meta">
            <span>{{ report.owner }}</span>
            <span>{{ report.generatedAt }}</span>
          </div>
        </article>
      </div>

      <section class="preview-panel">
        <div class="preview-toolbar">
          <div>
            <h2>{{ selectedReport.name }}</h2>
            <p>{{ selectedReport.range }} / {{ selectedReport.owner }}</p>
          </div>
          <div>
            <el-button :icon="View">预览</el-button>
            <el-button type="primary" :icon="Download">下载 PDF</el-button>
          </div>
        </div>

        <div class="preview-paper">
          <header>
            <span>KnowFlow Agent</span>
            <strong>{{ selectedReport.name }}</strong>
            <small>{{ selectedReport.range }}</small>
          </header>
          <section>
            <h3>核心结论</h3>
            <p>本周期知识库整体命中率保持在 87.5%，产品手册库和设备维修库表现稳定，HR 制度库存在制度覆盖不足。</p>
          </section>
          <section>
            <h3>需要补充的知识缺口</h3>
            <ul>
              <li>离职交接签字流程缺少标准文档。</li>
              <li>客户退货处理时效引用来源不够稳定。</li>
              <li>加班餐补标准需要拆分到财务制度库。</li>
            </ul>
          </section>
          <section>
            <h3>建议动作</h3>
            <p>优先补充 HR 和售后 SOP 文档，并把低评分问答转为知识库优化任务。</p>
          </section>
        </div>
      </section>
    </section>

    <el-dialog v-model="createVisible" title="生成报告" width="560px">
      <el-form label-width="96px">
        <el-form-item label="报告类型">
          <el-select v-model="reportType" style="width: 100%">
            <el-option label="知识库质量周报" value="quality" />
            <el-option label="售后问题复盘" value="service" />
            <el-option label="SOP 执行清单" value="sop" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker v-model="range" type="daterange" start-placeholder="开始日期" end-placeholder="结束日期" />
        </el-form-item>
        <el-form-item label="包含内容">
          <el-checkbox-group v-model="sections">
            <el-checkbox label="数据概览" />
            <el-checkbox label="引用来源" />
            <el-checkbox label="低评分问答" />
            <el-checkbox label="优化建议" />
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">开始生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { DocumentAdd, Download, Refresh, View } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import KfStatusTag from '@/components/knowflow/business/KfStatusTag.vue'
import { reportCards } from '@/components/knowflow/mock/knowflow.js'

const selectedReport = ref(reportCards[0])
const createVisible = ref(false)
const reportType = ref('quality')
const range = ref('')
const sections = ref(['数据概览', '引用来源', '低评分问答', '优化建议'])

const handleCreate = () => {
  createVisible.value = false
  ElMessage.success('报告生成任务已提交')
}
</script>

<style scoped>
.report-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.report-summary div,
.report-card,
.preview-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.report-summary div {
  padding: 18px;
}

.report-summary span,
.report-summary small {
  display: block;
  color: #64748b;
  font-size: 13px;
}

.report-summary strong {
  display: block;
  margin: 10px 0 6px;
  color: #172033;
  font-size: 28px;
}

.report-layout {
  display: grid;
  grid-template-columns: 380px minmax(0, 1fr);
  gap: 18px;
}

.report-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.report-card {
  padding: 16px;
  cursor: pointer;
}

.report-card.active {
  border-color: #14b8a6;
  box-shadow: inset 3px 0 0 #0f766e, 0 10px 24px rgba(15, 23, 42, 0.04);
}

.report-card-head,
.report-meta,
.preview-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.report-card strong {
  display: block;
  color: #172033;
}

.report-card span,
.report-card p,
.report-meta,
.preview-toolbar p {
  color: #64748b;
  font-size: 13px;
}

.report-card p {
  line-height: 1.6;
}

.preview-panel {
  padding: 18px;
}

.preview-toolbar {
  margin-bottom: 18px;
}

.preview-toolbar h2 {
  margin: 0;
  color: #172033;
  font-size: 20px;
}

.preview-paper {
  min-height: 560px;
  padding: 28px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.preview-paper header {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
}

.preview-paper header span,
.preview-paper header small {
  color: #64748b;
  font-size: 13px;
}

.preview-paper header strong {
  color: #172033;
  font-size: 26px;
}

.preview-paper h3 {
  margin: 22px 0 8px;
  color: #172033;
  font-size: 16px;
}

.preview-paper p,
.preview-paper li {
  color: #334155;
  line-height: 1.8;
}

@media (max-width: 1080px) {
  .report-summary,
  .report-layout {
    grid-template-columns: 1fr;
  }
}
</style>
