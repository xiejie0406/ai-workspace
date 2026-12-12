<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>盘点单</h1>
        <p>通过盘点计划、盘点任务、复盘、差异分析和调整审批处理账实差异，保持库存变动可追溯。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="createPlan">新建盘点计划</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button @click="router.push('/knowflow/erp/warehouse')">库存台账</button>
      <button class="active">盘点计划</button>
      <button>盘点任务</button>
      <button @click="router.push('/knowflow/erp/inventory-adjustments')">差异调整审批</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">调整流水</button>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>盘点计划</strong>
        <span>发布计划后生成盘点任务；差异调整必须进入审批，不允许在台账上直接修改。</span>
      </div>
      <KfPaginatedTable :data="plans" v-loading="loading" height="260" size="small" border @row-click="selectPlan">
        <el-table-column prop="planNo" label="计划号" min-width="160" fixed />
        <el-table-column prop="planName" label="计划名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="135" />
        <el-table-column prop="scopeType" label="范围类型" width="105" />
        <el-table-column prop="scopeValue" label="范围值" min-width="130" />
        <el-table-column prop="blindCount" label="盲盘" width="80">
          <template #default="{ row }">{{ row.blindCount ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="115">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人" width="120" />
        <el-table-column label="操作" width="330" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 'draft'" @click.stop="publish(row)">发布</el-button>
            <el-button link type="primary" @click.stop="selectPlan(row)">报告</el-button>
            <el-button link type="warning" @click.stop="analyze(row)">差异分析</el-button>
            <el-button link type="success" @click.stop="createAdjustments(row)">生成调整审批</el-button>
            <el-button link type="primary" @click.stop="complete(row)">完成</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <section class="two-column">
      <div class="table-panel">
        <div class="panel-title">
          <strong>盘点任务</strong>
          <span>执行人只能提交盘点结果，差异是否调整由审批决定。</span>
        </div>
        <el-table :data="tasks" height="320" size="small" border>
          <el-table-column prop="taskNo" label="任务号" min-width="160" fixed />
          <el-table-column prop="planNo" label="计划号" min-width="150" />
          <el-table-column prop="warehouseName" label="仓库" min-width="120" />
          <el-table-column prop="locationCode" label="库位" width="110" />
          <el-table-column prop="lineCount" label="行数" width="80" />
          <el-table-column prop="status" label="状态" width="105">
            <template #default="{ row }">{{ statusText(row.status) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" :disabled="!['released', 'recount_pending'].includes(row.status)" @click="startTask(row)">开始</el-button>
              <el-button link type="success" :disabled="!['released', 'counting'].includes(row.status)" @click="submitTask(row, 'none')">无差异</el-button>
              <el-button link type="warning" :disabled="!['released', 'counting'].includes(row.status)" @click="submitTask(row, 'loss')">盘亏</el-button>
              <el-button link type="primary" :disabled="!['recount_pending', 'recounting'].includes(row.status)" @click="recountTask(row)">复盘</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="table-panel">
        <div class="panel-title">
          <strong>差异原因库</strong>
          <span>用于规范盘点差异分析和审批意见。</span>
        </div>
        <el-table :data="reasons" height="320" size="small" border>
          <el-table-column prop="reasonCode" label="原因编码" min-width="120" />
          <el-table-column prop="reasonName" label="原因名称" min-width="140" />
          <el-table-column prop="riskLevel" label="风险" width="90">
            <template #default="{ row }">
              <el-tag :type="row.riskLevel === 'high' ? 'danger' : 'warning'" effect="light">{{ row.riskLevel || '-' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="suggestion" label="处理建议" min-width="220" show-overflow-tooltip />
        </el-table>
      </div>
    </section>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files, Plus, Refresh, Van } from '@element-plus/icons-vue'
import {
  analyzeInventoryCountVariance,
  completeInventoryCountPlan,
  createInventoryCountAdjustments,
  createInventoryCountPlan,
  getInventoryCountPlans,
  getInventoryCountReasons,
  getInventoryCountReport,
  getInventoryCountTasks,
  publishInventoryCountPlan,
  startInventoryCountTask,
  submitInventoryCountTask,
  submitInventoryRecountTask
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const loading = ref(false)
const plans = ref([])
const tasks = ref([])
const reasons = ref([])
const selectedPlanNo = ref('')
const report = reactive({})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const [planData, taskData, reasonData] = await Promise.all([
      getInventoryCountPlans({}),
      getInventoryCountTasks({}),
      getInventoryCountReasons()
    ])
    plans.value = planData || []
    tasks.value = taskData || []
    reasons.value = reasonData || []
    selectedPlanNo.value = selectedPlanNo.value || plans.value[0]?.planNo || ''
    if (selectedPlanNo.value) {
      await loadReport(selectedPlanNo.value)
    }
  } catch (error) {
    ElMessage.error('盘点数据查询失败')
  } finally {
    loading.value = false
  }
}

async function createPlan() {
  try {
    const result = await createInventoryCountPlan({
      planName: `循环盘点 ${new Date().toLocaleString()}`,
      countType: 'cycle_count',
      warehouseCode: 'WH-EAST-FG',
      scopeType: 'warehouse',
      scopeValue: 'WH-EAST-FG',
      blindCount: true,
      recountThresholdQty: 5,
      recountThresholdRate: 5,
      operatorName: '仓库主管'
    })
    selectedPlanNo.value = result.plan?.planNo || result.planNo
    ElMessage.success(`盘点计划已创建：${selectedPlanNo.value}`)
    await loadData()
  } catch (error) {
    ElMessage.error('盘点计划创建失败')
  }
}

async function publish(row) {
  try {
    await publishInventoryCountPlan(row.planNo, { operatorName: '仓库主管', idempotencyKey: `publish-${row.planNo}` })
    ElMessage.success('盘点计划已发布')
    await loadData()
  } catch (error) {
    ElMessage.error('盘点计划发布失败')
  }
}

async function selectPlan(row) {
  selectedPlanNo.value = row.planNo
  await loadReport(row.planNo)
}

async function loadReport(planNo) {
  const data = await getInventoryCountReport(planNo)
  Object.keys(report).forEach(key => delete report[key])
  Object.assign(report, data)
}

async function analyze(row) {
  try {
    await analyzeInventoryCountVariance(row.planNo, { operatorName: '仓库主管' })
    ElMessage.success('差异分析已完成')
    await selectPlan(row)
  } catch (error) {
    ElMessage.error('差异分析失败')
  }
}

async function createAdjustments(row) {
  try {
    const result = await createInventoryCountAdjustments(row.planNo, {
      operatorName: '仓库主管',
      idempotencyKey: `count-adjust-${row.planNo}`
    })
    ElMessage.success(`调整审批已生成：${result.createdApprovals?.length || 0}`)
    await selectPlan(row)
  } catch (error) {
    ElMessage.error('调整审批生成失败')
  }
}

async function complete(row) {
  try {
    await completeInventoryCountPlan(row.planNo, { operatorName: '仓库主管' })
    ElMessage.success('盘点计划已完成')
    await loadData()
  } catch (error) {
    ElMessage.error('盘点计划仍有待处理差异或审批')
  }
}

async function startTask(row) {
  try {
    await startInventoryCountTask(row.taskNo, { operatorName: '盘点员' })
    ElMessage.success('盘点任务已开始')
    await loadData()
  } catch (error) {
    ElMessage.error('盘点任务启动失败')
  }
}

async function submitTask(row, mode) {
  try {
    await submitInventoryCountTask(row.taskNo, {
      operatorName: '盘点员',
      resultMode: mode,
      varianceType: mode,
      remark: mode === 'none' ? '账实一致' : '发现盘亏，等待复核和审批'
    })
    ElMessage.success('盘点结果已提交')
    await loadData()
  } catch (error) {
    ElMessage.error('盘点结果提交失败')
  }
}

async function recountTask(row) {
  try {
    await submitInventoryRecountTask(row.taskNo, {
      operatorName: '复盘员',
      remark: '复盘确认差异'
    })
    ElMessage.success('复盘已提交')
    await loadData()
  } catch (error) {
    ElMessage.error('复盘提交失败')
  }
}

function statusType(status) {
  return {
    draft: 'info',
    released: 'warning',
    counting: 'primary',
    submitted: 'warning',
    approval_pending: 'warning',
    completed: 'success',
    recount_pending: 'danger'
  }[status] || 'info'
}

function statusText(status) {
  return {
    draft: '草稿',
    released: '已发布',
    counting: '盘点中',
    submitted: '已提交',
    approval_pending: '审批中',
    completed: '已完成',
    recount_pending: '待复盘',
    recounting: '复盘中'
  }[status] || status || '-'
}
</script>

<style scoped>
.warehouse-subpage {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.table-panel,
.summary-grid article,
.flow-strip {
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
}

p {
  margin: 7px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.header-actions,
.flow-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.flow-strip {
  padding: 10px;
}

.flow-strip button {
  min-height: 34px;
  padding: 0 12px;
  color: #475569;
  font-weight: 700;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.flow-strip button.active {
  color: #0f766e;
  background: #ecfeff;
  border-color: #99f6e4;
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
  line-height: 1.5;
}

.summary-grid strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 24px;
}

.table-panel {
  min-width: 0;
  padding: 12px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

.two-column {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr);
  gap: 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .summary-grid,
  .two-column {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
