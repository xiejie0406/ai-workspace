<template>
  <section class="erp-report-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">报表分析</p>
        <h1>生产报表</h1>
        <p class="subtitle">跟踪生产达成率、工单延期、设备负荷与不良率，定位交付与质量风险。</p>
      </div>
      <div class="filters">
        <el-select v-model="workshop" size="small">
          <el-option label="全部车间" value="all" />
          <el-option label="装配一车间" value="assembly" />
          <el-option label="机加工车间" value="machining" />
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
          <strong>生产达成趋势</strong>
          <span>计划数量、完工数量与达成率</span>
        </div>
        <div class="trend-list">
          <div v-for="item in productionTrend" :key="item.week" class="trend-row">
            <span>{{ item.week }}</span>
            <div class="bar-track">
              <i class="bar completed" :style="{ width: `${item.completedPercent}%` }"></i>
            </div>
            <em>{{ item.completedQty }}</em>
            <div class="bar-track slim">
              <i class="bar achievement" :style="{ width: `${item.achievementRate}%` }"></i>
            </div>
            <em>{{ item.achievementRate }}%</em>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-title">
          <strong>设备负荷</strong>
          <span>按工作中心统计</span>
        </div>
        <div class="load-list">
          <div v-for="item in equipmentLoads" :key="item.name">
            <div>
              <strong>{{ item.name }}</strong>
              <span>{{ item.workOrders }} 张工单</span>
            </div>
            <div class="bar-track">
              <i class="bar load" :style="{ width: `${item.load}%` }"></i>
            </div>
            <em>{{ item.load }}%</em>
          </div>
        </div>
      </article>
    </section>

    <section class="panel">
      <div class="panel-title">
        <strong>生产明细</strong>
        <span>生产订单、工单延期、设备负荷和不良率</span>
      </div>
      <el-table :data="detailRows" border>
        <el-table-column prop="productionOrderNo" label="生产订单" width="150" />
        <el-table-column prop="product" label="成品商品" min-width="160" />
        <el-table-column prop="plannedQty" label="计划数量" width="100" align="right" />
        <el-table-column prop="completedQty" label="完工数量" width="100" align="right" />
        <el-table-column prop="achievementRate" label="生产达成率" width="120" align="right" />
        <el-table-column prop="delayDays" label="工单延期" width="100" align="right" />
        <el-table-column prop="equipmentLoad" label="设备负荷" width="100" align="right" />
        <el-table-column prop="defectRate" label="不良率" width="90" align="right" />
        <el-table-column prop="status" label="状态" width="110">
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

const workshop = ref('all')

const metrics = [
  { label: '生产达成率', value: '94.2%', hint: '计划 12,800 / 完工 12,060', level: 'good' },
  { label: '工单延期', value: '7 单', hint: '平均延期 1.9 天', level: 'warn' },
  { label: '设备负荷', value: '86%', hint: '装配线接近满载', level: 'warn' },
  { label: '不良率', value: '1.8%', hint: '目标 ≤2.0%', level: 'good' }
]

const productionTrend = [
  { week: 'W1', completedPercent: 72, completedQty: '2,820', achievementRate: 91 },
  { week: 'W2', completedPercent: 80, completedQty: '3,140', achievementRate: 93 },
  { week: 'W3', completedPercent: 88, completedQty: '3,460', achievementRate: 95 },
  { week: 'W4', completedPercent: 100, completedQty: '3,920', achievementRate: 96 }
]

const equipmentLoads = [
  { name: '装配线 A', workOrders: 18, load: 92 },
  { name: 'CNC-01', workOrders: 12, load: 88 },
  { name: '测试台 T2', workOrders: 15, load: 79 },
  { name: '包装线 P1', workOrders: 9, load: 64 }
]

const detailRows = [
  { productionOrderNo: 'MO-202605-018', product: 'KF-MOTOR-22 驱动组件', plannedQty: 3200, completedQty: 3100, achievementRate: '96.9%', delayDays: 0, equipmentLoad: '92%', defectRate: '1.4%', status: '正常', type: 'success', note: '装配线 A 负荷较高，仍可按期交付' },
  { productionOrderNo: 'MO-202605-021', product: 'KF-SHELL-18 定制外壳', plannedQty: 1800, completedQty: 1520, achievementRate: '84.4%', delayDays: 3, equipmentLoad: '88%', defectRate: '2.6%', status: '延期', type: 'danger', note: 'CNC 工序返修较多，影响后续装配' },
  { productionOrderNo: 'MO-202605-024', product: 'KF-CTRL-10 控制板', plannedQty: 2600, completedQty: 2470, achievementRate: '95.0%', delayDays: 1, equipmentLoad: '79%', defectRate: '1.9%', status: '关注', type: 'warning', note: '测试台排队，需协调夜班资源' },
  { productionOrderNo: 'MO-202605-027', product: 'KF-PACK-22 套装包', plannedQty: 5200, completedQty: 4970, achievementRate: '95.6%', delayDays: 0, equipmentLoad: '64%', defectRate: '0.7%', status: '正常', type: 'success', note: '包装线产能充足' }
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

.subtitle,
.metric-card span,
.metric-card small,
.panel-title span,
.trend-row span,
.load-list span {
  color: #64748b;
}

.subtitle {
  margin: 8px 0 0;
}

.filters {
  display: flex;
  gap: 8px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(150px, 1fr));
  gap: 12px;
}

.metric-card,
.panel {
  padding: 16px;
}

.metric-card span,
.metric-card small,
.panel-title span,
.trend-row span,
.load-list span {
  font-size: 12px;
}

.metric-card strong {
  display: block;
  margin: 10px 0 8px;
  color: #111827;
  font-size: 28px;
}

.metric-card.good strong {
  color: #0f766e;
}

.metric-card.warn strong {
  color: #b45309;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 16px;
}

.panel-title {
  display: flex;
  justify-content: space-between;
  margin-bottom: 14px;
}

.panel-title strong {
  color: #111827;
}

.trend-list,
.load-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 42px minmax(140px, 1fr) 64px minmax(90px, 0.5fr) 48px;
  gap: 10px;
  align-items: center;
}

.load-list > div {
  display: grid;
  grid-template-columns: 110px minmax(120px, 1fr) 48px;
  gap: 10px;
  align-items: center;
}

.load-list strong {
  display: block;
  color: #111827;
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

.bar.completed {
  background: #2563eb;
}

.bar.achievement,
.bar.load {
  background: #0f766e;
}

em {
  color: #334155;
  font-size: 12px;
  font-style: normal;
  font-weight: 700;
}

@media (max-width: 1080px) {
  .metric-grid,
  .content-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 760px) {
  .page-head,
  .metric-grid,
  .content-grid {
    grid-template-columns: 1fr;
  }

  .page-head {
    flex-direction: column;
  }
}
</style>
