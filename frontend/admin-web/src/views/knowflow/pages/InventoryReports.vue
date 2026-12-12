<template>
  <section class="erp-report-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">报表分析</p>
        <h1>库存报表</h1>
        <p class="subtitle">跟踪库存金额、呆滞库存、周转天数、缺料清单与库存差异。</p>
      </div>
      <div class="filters">
        <el-select v-model="warehouse" size="small">
          <el-option label="全部仓库" value="all" />
          <el-option label="原料仓" value="raw" />
          <el-option label="成品仓" value="fg" />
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
          <strong>库存金额趋势</strong>
          <span>按仓库汇总库存估值</span>
        </div>
        <div class="trend-list">
          <div v-for="item in inventoryTrend" :key="item.month" class="trend-row">
            <span>{{ item.month }}</span>
            <div class="bar-track">
              <i class="bar amount" :style="{ width: `${item.amountPercent}%` }"></i>
            </div>
            <em>{{ item.amount }}</em>
            <div class="bar-track slim">
              <i class="bar turnover" :style="{ width: `${item.turnoverPercent}%` }"></i>
            </div>
            <em>{{ item.turnoverDays }}天</em>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-title">
          <strong>缺料清单</strong>
          <span>影响生产与交付的物料</span>
        </div>
        <div class="shortage-list">
          <div v-for="item in shortages" :key="item.itemCode">
            <div>
              <strong>{{ item.itemCode }}</strong>
              <span>{{ item.itemName }}</span>
            </div>
            <em>{{ item.shortageQty }}</em>
            <el-tag :type="item.type" effect="light">{{ item.level }}</el-tag>
          </div>
        </div>
      </article>
    </section>

    <section class="panel">
      <div class="panel-title">
        <strong>库存明细</strong>
        <span>库存金额、呆滞、周转、缺料和差异同表查看</span>
      </div>
      <el-table :data="detailRows" border>
        <el-table-column prop="itemCode" label="商品编码" width="140" />
        <el-table-column prop="itemName" label="商品名称" min-width="160" />
        <el-table-column prop="warehouse" label="仓库" width="100" />
        <el-table-column prop="inventoryAmount" label="库存金额" width="120" align="right" />
        <el-table-column prop="idleDays" label="呆滞天数" width="100" align="right" />
        <el-table-column prop="turnoverDays" label="周转天数" width="100" align="right" />
        <el-table-column prop="shortageQty" label="缺料数量" width="100" align="right" />
        <el-table-column prop="varianceQty" label="库存差异" width="100" align="right" />
        <el-table-column prop="sourceDoc" label="来源单据" min-width="160" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.type" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </section>
</template>

<script setup>
import { ref } from 'vue'

const warehouse = ref('all')

const metrics = [
  { label: '库存金额', value: '¥312.5万', hint: '较上月 +4.8%', level: '' },
  { label: '呆滞库存', value: '¥46.2万', hint: '超过 90 天未动销', level: 'warn' },
  { label: '平均周转天数', value: '38 天', hint: '目标 ≤35 天', level: 'warn' },
  { label: '缺料清单', value: '14 项', hint: '影响 9 张订单', level: 'danger' },
  { label: '库存差异', value: '¥1.8万', hint: '盘点待复核', level: '' }
]

const inventoryTrend = [
  { month: '01月', amountPercent: 78, amount: '¥286万', turnoverPercent: 72, turnoverDays: 42 },
  { month: '02月', amountPercent: 82, amount: '¥298万', turnoverPercent: 67, turnoverDays: 40 },
  { month: '03月', amountPercent: 80, amount: '¥292万', turnoverPercent: 63, turnoverDays: 38 },
  { month: '04月', amountPercent: 88, amount: '¥304万', turnoverPercent: 60, turnoverDays: 36 },
  { month: '05月', amountPercent: 100, amount: '¥313万', turnoverPercent: 58, turnoverDays: 38 }
]

const shortages = [
  { itemCode: 'RM-AL-6061', itemName: '铝型材 6061', shortageQty: '1,200 kg', level: '高', type: 'danger' },
  { itemCode: 'RM-BOLT-M6', itemName: 'M6 螺栓', shortageQty: '8,500 pcs', level: '中', type: 'warning' },
  { itemCode: 'PK-BOX-22', itemName: '定制包装箱', shortageQty: '600 pcs', level: '中', type: 'warning' }
]

const detailRows = [
  { itemCode: 'RM-AL-6061', itemName: '铝型材 6061', warehouse: '原料仓', inventoryAmount: '¥38.6万', idleDays: 12, turnoverDays: 24, shortageQty: '1,200', varianceQty: '0', sourceDoc: 'PR-202605-018', status: '缺料', type: 'danger' },
  { itemCode: 'PK-BOX-22', itemName: '定制包装箱', warehouse: '包材仓', inventoryAmount: '¥18.4万', idleDays: 118, turnoverDays: 76, shortageQty: '600', varianceQty: '-24', sourceDoc: 'COUNT-202605-006', status: '复核', type: 'warning' },
  { itemCode: 'FG-MOTOR-22', itemName: '驱动组件成品', warehouse: '成品仓', inventoryAmount: '¥92.1万', idleDays: 8, turnoverDays: 31, shortageQty: '0', varianceQty: '0', sourceDoc: 'FGIN-202605-012', status: '正常', type: 'success' },
  { itemCode: 'RM-BOLT-M6', itemName: 'M6 螺栓', warehouse: '原料仓', inventoryAmount: '¥6.8万', idleDays: 21, turnoverDays: 18, shortageQty: '8,500', varianceQty: '+180', sourceDoc: 'PR-202605-021', status: '缺料', type: 'danger' }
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
.shortage-list span {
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
.shortage-list span {
  font-size: 12px;
}

.metric-card strong {
  display: block;
  margin: 10px 0 8px;
  color: #111827;
  font-size: 28px;
}

.metric-card.warn strong {
  color: #b45309;
}

.metric-card.danger strong {
  color: #b91c1c;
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
.shortage-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 44px minmax(140px, 1fr) 72px minmax(90px, 0.5fr) 54px;
  gap: 10px;
  align-items: center;
}

.shortage-list > div {
  display: grid;
  grid-template-columns: minmax(120px, 1fr) 86px 64px;
  gap: 10px;
  align-items: center;
}

.shortage-list strong {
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

.bar.amount {
  background: #2563eb;
}

.bar.turnover {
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
