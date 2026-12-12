<template>
  <div class="roadmap-page">
    <KfPageHeader
      :eyebrow="moduleMeta.phase"
      :title="moduleMeta.title"
      :description="moduleMeta.description"
    >
      <el-button :icon="DocumentChecked">查看路线图</el-button>
    </KfPageHeader>

    <section class="roadmap-hero">
      <div class="hero-copy">
        <el-tag type="info" effect="plain">规划模块</el-tag>
        <h2>{{ moduleMeta.value }}</h2>
        <p>{{ moduleMeta.flow }}</p>
      </div>
      <div class="hero-status">
        <span>当前阶段</span>
        <strong>{{ moduleMeta.phase }}</strong>
      </div>
    </section>

    <section class="roadmap-grid">
      <div class="roadmap-panel">
        <div class="panel-title">
          <el-icon><Files /></el-icon>
          <span>核心对象</span>
        </div>
        <div class="object-list">
          <span v-for="item in moduleMeta.objects" :key="item">{{ item }}</span>
        </div>
      </div>

      <div class="roadmap-panel">
        <div class="panel-title">
          <el-icon><Operation /></el-icon>
          <span>后续阶段</span>
        </div>
        <ol class="phase-list">
          <li v-for="item in moduleMeta.steps" :key="item">{{ item }}</li>
        </ol>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { DocumentChecked, Files, Operation } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'

const route = useRoute()

const fallbackMeta = {
  title: route.meta?.title?.replace(' - KnowFlow ERP', '') || 'ERP 模块',
  description: '该模块已纳入 KnowFlow ERP 扩展蓝图，后续会按业务闭环逐步接入真实数据和审批审计。',
  value: '让业务流程从单点页面进入可追溯、可运营的 ERP 闭环。',
  flow: '页面将围绕来源单据、业务明细、状态流转、审计记录和 AI 建议形成统一工作台。',
  phase: 'Phase 0 菜单骨架',
  objects: ['业务单据', '状态流转', '关联记录', '审计日志'],
  steps: ['完善列表和筛选', '补齐详情与编辑', '接入后端接口', '加入权限和审计']
}

const moduleMeta = computed(() => ({
  ...fallbackMeta,
  ...(route.meta?.roadmap || {})
}))
</script>

<style scoped>
.roadmap-page {
  color: #172033;
}

.roadmap-hero,
.roadmap-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.roadmap-hero {
  display: flex;
  gap: 24px;
  align-items: stretch;
  justify-content: space-between;
  padding: 24px;
}

.hero-copy {
  max-width: 760px;
}

.hero-copy h2 {
  margin: 14px 0 10px;
  font-size: 22px;
  letter-spacing: 0;
}

.hero-copy p {
  margin: 0;
  color: #64748b;
  line-height: 1.7;
}

.hero-status {
  display: flex;
  flex: 0 0 190px;
  flex-direction: column;
  justify-content: center;
  padding: 18px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.hero-status span {
  color: #64748b;
  font-size: 13px;
}

.hero-status strong {
  margin-top: 8px;
  color: #0f766e;
  font-size: 18px;
}

.roadmap-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  margin-top: 16px;
}

.roadmap-panel {
  padding: 20px;
}

.panel-title {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 16px;
  font-weight: 760;
}

.object-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.object-list span {
  padding: 8px 10px;
  color: #334155;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.phase-list {
  display: grid;
  gap: 10px;
  margin: 0;
  padding-left: 20px;
  color: #334155;
}

.phase-list li {
  line-height: 1.6;
}

@media (max-width: 900px) {
  .roadmap-hero,
  .roadmap-grid {
    grid-template-columns: 1fr;
  }

  .roadmap-hero {
    flex-direction: column;
  }

  .hero-status {
    flex-basis: auto;
  }
}
</style>
