<template>
  <div class="trace-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 质量管理</span>
        <h1>批次追溯</h1>
        <p>从成品批次反查原料入库、检验、生产工单、完工入库和销售出库，形成质量问题定位依据。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.push('/knowflow/erp/quality/finished-inspection')">成品检验</el-button>
        <el-button type="primary" :icon="Search" @click="applySearch">查询批次</el-button>
      </div>
    </header>

    <section class="filter-panel">
      <el-input v-model="query.lotNo" placeholder="输入批次号，例如 FG-CASE-260504" clearable />
      <el-select v-model="query.item" placeholder="商品" clearable>
        <el-option label="智能控制器外壳" value="智能控制器外壳" />
        <el-option label="装配套件" value="装配套件" />
        <el-option label="ABS 原料" value="ABS 原料" />
      </el-select>
      <el-select v-model="query.direction" placeholder="追溯方向">
        <el-option label="正向 + 反向" value="all" />
        <el-option label="反查原料和工单" value="backward" />
        <el-option label="正查出库和客户" value="forward" />
      </el-select>
    </section>

    <section class="summary-grid">
      <article>
        <span>批次号</span>
        <strong>{{ activeLot.lotNo }}</strong>
        <small>{{ activeLot.item }}</small>
      </article>
      <article>
        <span>当前库存状态</span>
        <strong>{{ activeLot.stockStatus }}</strong>
        <small>{{ activeLot.warehouse }} / {{ activeLot.location }}</small>
      </article>
      <article>
        <span>质量结论</span>
        <strong>{{ activeLot.qualityResult }}</strong>
        <small>{{ activeLot.qualityDoc }}</small>
      </article>
      <article>
        <span>关联客户 / 供应商</span>
        <strong>{{ activeLot.party }}</strong>
        <small>{{ activeLot.partyRole }}</small>
      </article>
    </section>

    <section class="trace-layout">
      <main class="timeline-panel">
        <div class="panel-title">
          <div>
            <strong>批次时间线</strong>
            <span>按入库、检验、工单、完工、出库顺序展示，方便定位质量问题发生点。</span>
          </div>
        </div>

        <el-timeline>
          <el-timeline-item
            v-for="node in activeLot.timeline"
            :key="node.no"
            :timestamp="node.time"
            :type="node.type"
            placement="top"
          >
            <article class="timeline-card">
              <div class="timeline-head">
                <div>
                  <span>{{ node.stage }}</span>
                  <strong>{{ node.title }}</strong>
                </div>
                <el-tag :type="node.type" effect="light">{{ node.status }}</el-tag>
              </div>
              <p>{{ node.description }}</p>
              <div class="doc-row">
                <el-tag v-for="doc in node.documents" :key="doc" effect="plain">{{ doc }}</el-tag>
              </div>
            </article>
          </el-timeline-item>
        </el-timeline>
      </main>

      <aside class="side-panel">
        <div class="panel-title">
          <div>
            <strong>关联对象</strong>
            <span>采购、生产、库存和质量单据挂载点。</span>
          </div>
        </div>
        <div class="object-list">
          <article v-for="item in activeLot.objects" :key="item.no">
            <span>{{ item.module }}</span>
            <strong>{{ item.no }}</strong>
            <small>{{ item.text }}</small>
          </article>
        </div>
      </aside>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>用料与出库明细</strong>
          <span>成品批次可反查原料批次，也可正查发货客户。</span>
        </div>
      </div>
      <el-table :data="activeLot.lines" size="small" border>
        <el-table-column prop="direction" label="方向" width="100">
          <template #default="{ row }">
            <el-tag :type="row.direction === '反向' ? 'warning' : 'success'" effect="light">{{ row.direction }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="objectType" label="对象类型" width="120" />
        <el-table-column prop="objectNo" label="对象单号" min-width="150" />
        <el-table-column prop="item" label="商品" min-width="160" show-overflow-tooltip />
        <el-table-column prop="lotNo" label="批次" min-width="140" />
        <el-table-column prop="qty" label="数量" width="100" />
        <el-table-column prop="qualityStatus" label="质量状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.qualityStatus === '合格' ? 'success' : 'warning'" effect="light">{{ row.qualityStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="220" show-overflow-tooltip />
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Search } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const query = reactive({
  lotNo: route.query.lot || 'FG-CASE-260504',
  item: '',
  direction: 'all'
})

const lots = [
  {
    lotNo: 'FG-CASE-260504',
    item: '智能控制器外壳',
    stockStatus: '部分可用',
    warehouse: '成品仓',
    location: 'FG-A-03',
    qualityResult: '待复检',
    qualityDoc: 'FQC-260504-003',
    party: '远东电子 / 华南塑胶原料',
    partyRole: '客户 / 供应商',
    timeline: [
      {
        no: 'T1',
        stage: '入库',
        title: '原料到货入库',
        time: '2026-05-01 09:20',
        status: '待检入库',
        type: 'warning',
        description: 'ABS 原料批次 RM-ABS-260501 由采购到货单进入待检区。',
        documents: ['PO-260501', 'GRN-260504-011', 'QC-A01']
      },
      {
        no: 'T2',
        stage: '检验',
        title: '来料检验',
        time: '2026-05-02 10:35',
        status: '让步接收',
        type: 'warning',
        description: '来料检验 IQC-260504-001 判定 48 袋合格，2 袋冻结待供应商处理。',
        documents: ['IQC-260504-001', 'QN-260504-002']
      },
      {
        no: 'T3',
        stage: '工单',
        title: '生产工单消耗',
        time: '2026-05-03 08:30',
        status: '已领料',
        type: 'primary',
        description: '工单 WO-260504-006 领用 RM-ABS-260501，用于生产订单 MO-260504-003。',
        documents: ['MO-260504-003', 'WO-260504-006', 'PICK-260503-008']
      },
      {
        no: 'T4',
        stage: '完工',
        title: '成品完工入库',
        time: '2026-05-04 16:10',
        status: '成品待检',
        type: 'warning',
        description: '成品批次 FG-CASE-260504 完工入库，进入成品检验。',
        documents: ['FG-IN-260504-005', 'FQC-260504-003']
      },
      {
        no: 'T5',
        stage: '出库',
        title: '销售出库预留',
        time: '2026-05-05 09:00',
        status: '部分预留',
        type: 'success',
        description: '合格数量预留给销售订单 SO-260430-018，不良数量暂不允许出库。',
        documents: ['SO-260430-018', 'OUT-260505-006']
      }
    ],
    objects: [
      { module: '采购', no: 'PO-260501', text: '采购 ABS 原料 50 袋' },
      { module: '库存', no: 'GRN-260504-011', text: '到货进入待检区 QC-A01' },
      { module: '质量', no: 'IQC-260504-001', text: '来料检验让步接收' },
      { module: '生产', no: 'WO-260504-006', text: '注塑工单消耗原料批次' },
      { module: '质量', no: 'FQC-260504-003', text: '成品检验 20 PCS 待复检' },
      { module: '销售', no: 'SO-260430-018', text: '客户发货批次预留' }
    ],
    lines: [
      { direction: '反向', objectType: '原料批次', objectNo: 'RM-ABS-260501', item: 'ABS 原料', lotNo: 'RM-ABS-260501', qty: '48 袋', qualityStatus: '让步接收', remark: '来源于华南塑胶原料，到货后经 IQC 放行。' },
      { direction: '反向', objectType: '工单', objectNo: 'WO-260504-006', item: '智能控制器外壳', lotNo: 'FG-CASE-260504', qty: '1000 PCS', qualityStatus: '合格', remark: '注塑工序首件检验通过。' },
      { direction: '正向', objectType: '成品检验', objectNo: 'FQC-260504-003', item: '智能控制器外壳', lotNo: 'FG-CASE-260504', qty: '980 / 20', qualityStatus: '待复检', remark: '20 PCS 外观划伤等待复检。' },
      { direction: '正向', objectType: '销售出库', objectNo: 'OUT-260505-006', item: '智能控制器外壳', lotNo: 'FG-CASE-260504', qty: '600 PCS', qualityStatus: '合格', remark: '仅允许分配合格数量。' }
    ]
  }
]

const activeLot = computed(() => lots.find(item => item.lotNo === query.lotNo) || lots[0])

function applySearch() {
  ElMessage.success(`已定位批次：${activeLot.value.lotNo}`)
}
</script>

<style scoped>
.trace-page {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.filter-panel,
.summary-grid article,
.timeline-panel,
.side-panel,
.table-panel {
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);
}

.page-header {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 24px;
}

.eyebrow {
  display: inline-block;
  margin-bottom: 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 760;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
  letter-spacing: 0;
}

p {
  margin: 7px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-panel {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 180px 180px;
  gap: 10px;
  padding: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.summary-grid article {
  min-height: 92px;
  padding: 13px;
}

.summary-grid span,
.summary-grid small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.summary-grid strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 20px;
  overflow-wrap: anywhere;
}

.trace-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 14px;
}

.timeline-panel,
.side-panel,
.table-panel {
  min-width: 0;
  padding: 14px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
}

.panel-title span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.timeline-card {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.timeline-head {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
}

.timeline-head span {
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}

.timeline-head strong {
  display: block;
  margin-top: 4px;
  color: #0f172a;
}

.doc-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.object-list {
  display: grid;
  gap: 10px;
}

.object-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.object-list span,
.object-list small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.object-list strong {
  display: block;
  margin: 5px 0;
  color: #0f172a;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .filter-panel,
  .summary-grid,
  .trace-layout {
    grid-template-columns: 1fr;
  }
}
</style>
