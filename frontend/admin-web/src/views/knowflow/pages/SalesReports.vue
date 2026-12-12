<template>
  <section class="erp-report-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">报表分析</p>
        <h1>销售报表</h1>
        <p class="subtitle">分析客户销售排行、商品销售排行、报价转化率与订单交付准时率。</p>
      </div>
      <div class="filters">
        <el-select v-model="period" size="small">
          <el-option label="近 30 天" value="30d" />
          <el-option label="近 90 天" value="90d" />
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
          <strong>销售趋势</strong>
          <span>销售额与报价转化率</span>
        </div>
        <div class="trend-list">
          <div v-for="item in salesTrend" :key="item.week" class="trend-row">
            <span>{{ item.week }}</span>
            <div class="bar-track">
              <i class="bar sales" :style="{ width: `${item.salesPercent}%` }"></i>
            </div>
            <em>{{ item.salesAmount }}</em>
            <div class="bar-track slim">
              <i class="bar conversion" :style="{ width: `${item.conversion}%` }"></i>
            </div>
            <em>{{ item.conversion }}%</em>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-title">
          <strong>交付准时率</strong>
          <span>按客户订单统计</span>
        </div>
        <div class="delivery-list">
          <div v-for="item in deliveryRows" :key="item.customer">
            <div>
              <strong>{{ item.customer }}</strong>
              <span>{{ item.orders }} 单</span>
            </div>
            <div class="bar-track">
              <i class="bar delivery" :style="{ width: `${item.onTimeRate}%` }"></i>
            </div>
            <em>{{ item.onTimeRate }}%</em>
          </div>
        </div>
      </article>
    </section>

    <section class="panel">
      <div class="panel-title">
        <strong>销售排行明细</strong>
        <span>客户、商品、报价转化与交付表现</span>
      </div>
      <el-table :data="detailRows" border>
        <el-table-column prop="rank" label="排名" width="72" align="center" />
        <el-table-column prop="name" label="对象" min-width="160" />
        <el-table-column prop="type" label="类型" width="90" />
        <el-table-column prop="salesAmount" label="销售额" width="130" align="right" />
        <el-table-column prop="orderCount" label="订单数" width="100" align="right" />
        <el-table-column prop="quoteConversion" label="报价转化率" width="120" align="right" />
        <el-table-column prop="onTimeRate" label="交付准时率" width="120" align="right" />
        <el-table-column prop="grossMargin" label="毛利率" width="100" align="right" />
        <el-table-column prop="note" label="说明" min-width="220" show-overflow-tooltip />
      </el-table>
    </section>
  </section>
</template>

<script setup>
import { ref } from 'vue'

const period = ref('30d')

const metrics = [
  { label: '销售额', value: '¥486.2万', hint: '已确认销售订单口径', level: 'good' },
  { label: '客户销售排行', value: 'A 客户', hint: '贡献 ¥126.8万', level: '' },
  { label: '商品销售排行', value: 'KF-MOTOR-22', hint: '销售 1,860 件', level: '' },
  { label: '报价转化率', value: '41.5%', hint: '报价单转销售订单', level: 'good' },
  { label: '订单交付准时率', value: '92.4%', hint: '逾期 6 单', level: 'warn' }
]

const salesTrend = [
  { week: 'W1', salesPercent: 68, salesAmount: '¥92万', conversion: 36 },
  { week: 'W2', salesPercent: 74, salesAmount: '¥101万', conversion: 39 },
  { week: 'W3', salesPercent: 88, salesAmount: '¥120万', conversion: 42 },
  { week: 'W4', salesPercent: 100, salesAmount: '¥136万', conversion: 45 }
]

const deliveryRows = [
  { customer: '华东装备', orders: 18, onTimeRate: 96 },
  { customer: '北辰制造', orders: 15, onTimeRate: 91 },
  { customer: '岭南机电', orders: 12, onTimeRate: 88 },
  { customer: '西部工贸', orders: 9, onTimeRate: 82 }
]

const detailRows = [
  { rank: 1, name: '华东装备有限公司', type: '客户', salesAmount: '¥126.8万', orderCount: 18, quoteConversion: '48.6%', onTimeRate: '96.0%', grossMargin: '29.4%', note: '标准件复购稳定，交付风险低' },
  { rank: 2, name: '北辰制造集团', type: '客户', salesAmount: '¥98.3万', orderCount: 15, quoteConversion: '43.2%', onTimeRate: '91.0%', grossMargin: '26.1%', note: '两张订单受缺料影响需跟进' },
  { rank: 3, name: 'KF-MOTOR-22 驱动组件', type: '商品', salesAmount: '¥86.5万', orderCount: 24, quoteConversion: '46.8%', onTimeRate: '94.5%', grossMargin: '31.2%', note: '商品销售排行第一，库存可覆盖两周' },
  { rank: 4, name: 'KF-SHELL-18 定制外壳', type: '商品', salesAmount: '¥72.4万', orderCount: 19, quoteConversion: '38.9%', onTimeRate: '87.3%', grossMargin: '24.7%', note: '定制交期波动较大，需提前锁定产能' }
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
.delivery-list span {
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
  grid-template-columns: repeat(5, minmax(150px, 1fr));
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
.delivery-list span {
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
.delivery-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 42px minmax(140px, 1fr) 72px minmax(90px, 0.45fr) 48px;
  gap: 10px;
  align-items: center;
}

.delivery-list > div {
  display: grid;
  grid-template-columns: 120px minmax(120px, 1fr) 48px;
  gap: 10px;
  align-items: center;
}

.delivery-list strong {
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

.bar.sales {
  background: #2563eb;
}

.bar.conversion,
.bar.delivery {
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
