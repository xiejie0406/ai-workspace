<template>
  <section class="erp-report-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">报表分析</p>
        <h1>经营看板</h1>
        <p class="subtitle">汇总销售、库存、交付、应收与 AI 任务质量，帮助管理层快速识别经营风险。</p>
      </div>
      <div class="filters">
        <el-select v-model="period" size="small">
          <el-option label="本月" value="month" />
          <el-option label="本季度" value="quarter" />
          <el-option label="本年" value="year" />
        </el-select>
        <el-button size="small">导出</el-button>
      </div>
    </header>

    <section class="metric-grid">
      <article v-for="metric in metrics" :key="metric.label" class="metric-card" :class="metric.level">
        <span>{{ metric.label }}</span>
        <strong>{{ metric.value }}</strong>
        <small>{{ metric.hint }}</small>
      </article>
    </section>

    <section class="content-grid">
      <article class="panel">
        <div class="panel-title">
          <strong>经营趋势</strong>
          <span>销售额、毛利率与库存金额</span>
        </div>
        <div class="trend-list">
          <div v-for="item in trendRows" :key="item.month" class="trend-row">
            <span>{{ item.month }}</span>
            <div class="bar-track">
              <i class="bar sales" :style="{ width: `${item.sales}%` }"></i>
            </div>
            <em>{{ item.salesAmount }}</em>
            <div class="bar-track slim">
              <i class="bar profit" :style="{ width: `${item.grossMargin}%` }"></i>
            </div>
            <em>{{ item.grossMargin }}%</em>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-title">
          <strong>风险分布</strong>
          <span>缺料、逾期交付、应收逾期与 AI 任务失败</span>
        </div>
        <div class="risk-list">
          <div v-for="risk in risks" :key="risk.label">
            <span>{{ risk.label }}</span>
            <strong>{{ risk.count }}</strong>
            <div class="bar-track">
              <i class="bar risk" :style="{ width: `${risk.percent}%` }"></i>
            </div>
          </div>
        </div>
      </article>
    </section>

    <section class="panel">
      <div class="panel-title">
        <strong>经营指标明细</strong>
        <span>按 PRD 6.9 经营看板指标拆解到责任模块</span>
      </div>
      <el-table :data="detailRows" border>
        <el-table-column prop="indicator" label="指标" min-width="120" />
        <el-table-column prop="module" label="业务模块" width="120" />
        <el-table-column prop="current" label="当前值" width="130" align="right" />
        <el-table-column prop="target" label="目标值" width="130" align="right" />
        <el-table-column prop="owner" label="负责人" width="110" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.type" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="note" label="说明" min-width="220" show-overflow-tooltip />
      </el-table>
    </section>
  </section>
</template>

<script setup>
import { ref } from 'vue'

const period = ref('month')

const metrics = [
  { label: '销售额', value: '¥486.2万', hint: '较上月 +12.4%', level: 'good' },
  { label: '订单数', value: '128', hint: '已确认销售订单', level: 'good' },
  { label: '毛利率', value: '27.8%', hint: '报价与成本联动统计', level: 'good' },
  { label: '库存金额', value: '¥312.5万', hint: '含原料、半成品、成品', level: '' },
  { label: '缺料风险', value: '14 项', hint: '影响 9 张销售订单', level: 'warn' },
  { label: '逾期交付', value: '6 单', hint: '平均逾期 2.8 天', level: 'warn' },
  { label: '应收逾期', value: '¥58.6万', hint: '30 天以上占 42%', level: 'danger' },
  { label: 'AI 任务失败率', value: '3.6%', hint: 'RFQ 识别与导入任务', level: '' }
]

const trendRows = [
  { month: '01月', sales: 62, salesAmount: '¥302万', grossMargin: 24 },
  { month: '02月', sales: 58, salesAmount: '¥284万', grossMargin: 23 },
  { month: '03月', sales: 73, salesAmount: '¥356万', grossMargin: 26 },
  { month: '04月', sales: 86, salesAmount: '¥421万', grossMargin: 27 },
  { month: '05月', sales: 100, salesAmount: '¥486万', grossMargin: 28 }
]

const risks = [
  { label: '缺料风险', count: '14 项', percent: 70 },
  { label: '逾期交付', count: '6 单', percent: 42 },
  { label: '应收逾期', count: '¥58.6万', percent: 63 },
  { label: 'AI 任务失败', count: '11 次', percent: 28 }
]

const detailRows = [
  { indicator: '销售额', module: '销售', current: '¥486.2万', target: '¥450万', owner: '销售部', status: '达标', type: 'success', note: '大客户 A 与渠道订单拉动本月销售增长' },
  { indicator: '订单数', module: '销售', current: '128', target: '120', owner: '销售部', status: '达标', type: 'success', note: '报价转销售订单链路稳定' },
  { indicator: '毛利率', module: '财务', current: '27.8%', target: '26%', owner: '财务部', status: '达标', type: 'success', note: '低毛利报价需继续审批管控' },
  { indicator: '库存金额', module: '库存', current: '¥312.5万', target: '¥300万', owner: '仓储部', status: '关注', type: 'warning', note: '呆滞库存集中在定制包装材料' },
  { indicator: '缺料风险', module: '生产', current: '14 项', target: '≤8 项', owner: '计划部', status: '预警', type: 'danger', note: '影响本周 9 张订单的齐套检查' },
  { indicator: '应收逾期', module: '财务', current: '¥58.6万', target: '≤¥35万', owner: '财务部', status: '预警', type: 'danger', note: '重点跟进 30 天以上账龄客户' }
]
</script>

<style scoped>
.erp-report-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head,
.metric-card,
.panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}

h1 {
  margin: 0;
  color: #111827;
  font-size: 24px;
}

.subtitle {
  margin: 8px 0 0;
  color: #64748b;
}

.filters {
  display: flex;
  gap: 8px;
  align-items: flex-start;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(160px, 1fr));
  gap: 12px;
}

.metric-card {
  padding: 16px;
}

.metric-card span,
.panel-title span,
.trend-row span,
.risk-list span {
  color: #64748b;
  font-size: 12px;
}

.metric-card strong {
  display: block;
  margin-top: 10px;
  color: #111827;
  font-size: 28px;
}

.metric-card small {
  display: block;
  margin-top: 8px;
  color: #64748b;
}

.metric-card.good strong {
  color: #0f766e;
}

.metric-card.warn strong {
  color: #b45309;
}

.metric-card.danger strong {
  color: #b91c1c;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(320px, 0.75fr);
  gap: 16px;
}

.panel {
  padding: 16px;
}

.panel-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.panel-title strong {
  color: #111827;
}

.trend-list,
.risk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 44px minmax(140px, 1fr) 72px minmax(90px, 0.5fr) 48px;
  gap: 10px;
  align-items: center;
}

.bar-track {
  height: 10px;
  overflow: hidden;
  background: #eef2f7;
  border-radius: 999px;
}

.bar-track.slim {
  height: 8px;
}

.bar {
  display: block;
  height: 100%;
  border-radius: inherit;
}

.bar.sales {
  background: #2563eb;
}

.bar.profit {
  background: #0f766e;
}

.bar.risk {
  background: #d97706;
}

.trend-row em {
  color: #334155;
  font-size: 12px;
  font-style: normal;
  font-weight: 700;
}

.risk-list > div {
  display: grid;
  grid-template-columns: 90px 72px minmax(120px, 1fr);
  gap: 10px;
  align-items: center;
}

.risk-list strong {
  color: #111827;
}

@media (max-width: 1080px) {
  .metric-grid,
  .content-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 760px) {
  .page-head,
  .content-grid,
  .metric-grid {
    grid-template-columns: 1fr;
  }

  .page-head {
    flex-direction: column;
  }

  .trend-row {
    grid-template-columns: 40px 1fr 64px;
  }

  .trend-row .slim,
  .trend-row em:last-child {
    display: none;
  }
}
</style>
