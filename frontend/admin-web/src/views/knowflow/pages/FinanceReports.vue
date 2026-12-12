<template>
  <section class="erp-report-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">报表分析</p>
        <h1>财务报表</h1>
        <p class="subtitle">查看应收账龄、应付账龄、收付款趋势与毛利分析，形成经营结算闭环。</p>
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
          <strong>收付款趋势</strong>
          <span>收款、付款与净现金流</span>
        </div>
        <div class="trend-list">
          <div v-for="item in cashTrend" :key="item.month" class="trend-row">
            <span>{{ item.month }}</span>
            <div class="bar-track">
              <i class="bar income" :style="{ width: `${item.incomePercent}%` }"></i>
            </div>
            <em>{{ item.income }}</em>
            <div class="bar-track slim">
              <i class="bar payment" :style="{ width: `${item.paymentPercent}%` }"></i>
            </div>
            <em>{{ item.payment }}</em>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-title">
          <strong>账龄结构</strong>
          <span>应收与应付按逾期区间拆分</span>
        </div>
        <div class="aging-list">
          <div v-for="item in agingRows" :key="item.bucket">
            <span>{{ item.bucket }}</span>
            <strong>{{ item.receivable }}</strong>
            <em>{{ item.payable }}</em>
          </div>
        </div>
      </article>
    </section>

    <section class="panel">
      <div class="panel-title">
        <strong>财务明细</strong>
        <span>应收账龄、应付账龄、收付款和毛利同表跟踪</span>
      </div>
      <el-table :data="detailRows" border>
        <el-table-column prop="partner" label="往来单位" min-width="160" />
        <el-table-column prop="type" label="类型" width="90" />
        <el-table-column prop="docNo" label="来源单据" width="150" />
        <el-table-column prop="agingBucket" label="账龄" width="100" />
        <el-table-column prop="amount" label="金额" width="120" align="right" />
        <el-table-column prop="receivedOrPaid" label="已收/已付" width="120" align="right" />
        <el-table-column prop="overdueDays" label="逾期天数" width="100" align="right" />
        <el-table-column prop="grossMargin" label="毛利率" width="90" align="right" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.tagType" effect="light">{{ row.status }}</el-tag>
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
  { label: '应收账龄', value: '¥218.4万', hint: '逾期 ¥58.6万', level: 'warn' },
  { label: '应付账龄', value: '¥146.9万', hint: '7 天内到期 ¥32.1万', level: '' },
  { label: '本月收款', value: '¥392.7万', hint: '较上月 +8.5%', level: 'good' },
  { label: '本月付款', value: '¥244.6万', hint: '采购与外协付款', level: '' },
  { label: '毛利分析', value: '27.8%', hint: '低毛利订单 5 单', level: 'good' }
]

const cashTrend = [
  { month: '01月', incomePercent: 68, income: '¥268万', paymentPercent: 58, payment: '¥188万' },
  { month: '02月', incomePercent: 64, income: '¥252万', paymentPercent: 61, payment: '¥198万' },
  { month: '03月', incomePercent: 78, income: '¥306万', paymentPercent: 66, payment: '¥214万' },
  { month: '04月', incomePercent: 86, income: '¥338万', paymentPercent: 72, payment: '¥232万' },
  { month: '05月', incomePercent: 100, income: '¥393万', paymentPercent: 76, payment: '¥245万' }
]

const agingRows = [
  { bucket: '未逾期', receivable: '应收 ¥159.8万', payable: '应付 ¥114.8万' },
  { bucket: '1-30 天', receivable: '应收 ¥34.2万', payable: '应付 ¥22.7万' },
  { bucket: '31-60 天', receivable: '应收 ¥18.6万', payable: '应付 ¥7.4万' },
  { bucket: '60 天以上', receivable: '应收 ¥5.8万', payable: '应付 ¥2.0万' }
]

const detailRows = [
  { partner: '华东装备有限公司', type: '应收', docNo: 'SO-202605-012', agingBucket: '未逾期', amount: '¥86.4万', receivedOrPaid: '¥42.0万', overdueDays: 0, grossMargin: '29.4%', status: '正常', tagType: 'success', note: '合同约定月结 30 天' },
  { partner: '北辰制造集团', type: '应收', docNo: 'SO-202604-028', agingBucket: '31-60 天', amount: '¥38.6万', receivedOrPaid: '¥0', overdueDays: 37, grossMargin: '26.1%', status: '催收', tagType: 'danger', note: '需销售与财务联合跟进' },
  { partner: '鑫源铝材', type: '应付', docNo: 'PO-202605-019', agingBucket: '1-30 天', amount: '¥32.1万', receivedOrPaid: '¥10.0万', overdueDays: 0, grossMargin: '-', status: '待付款', tagType: 'warning', note: '与本周到货入库单核对后付款' },
  { partner: '华南外协厂', type: '应付', docNo: 'PO-202604-044', agingBucket: '未逾期', amount: '¥21.8万', receivedOrPaid: '¥21.8万', overdueDays: 0, grossMargin: '-', status: '已结清', tagType: 'success', note: '外协加工费已核销' },
  { partner: '西部工贸', type: '应收', docNo: 'SO-202605-031', agingBucket: '未逾期', amount: '¥24.7万', receivedOrPaid: '¥12.0万', overdueDays: 0, grossMargin: '18.6%', status: '低毛利', tagType: 'warning', note: '低毛利订单需复盘报价成本' }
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
.aging-list span,
.aging-list em {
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
.aging-list span,
.aging-list em {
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
.aging-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 44px minmax(140px, 1fr) 72px minmax(90px, 0.5fr) 72px;
  gap: 10px;
  align-items: center;
}

.aging-list > div {
  display: grid;
  grid-template-columns: 80px 1fr 1fr;
  gap: 10px;
  align-items: center;
  min-height: 36px;
  padding-bottom: 10px;
  border-bottom: 1px solid #eef2f7;
}

.aging-list strong {
  color: #111827;
  font-size: 13px;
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

.bar.income {
  background: #0f766e;
}

.bar.payment {
  background: #2563eb;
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
