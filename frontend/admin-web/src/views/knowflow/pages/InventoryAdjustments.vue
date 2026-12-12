<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>库存调整</h1>
        <p>库存调整只创建调整草稿和审批，审批通过后才由后端写入库存余额与流水，避免绕过单据裸改库存。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button @click="router.push('/knowflow/erp/inventory-counts')">盘点差异</button>
      <button class="active">调整申请</button>
      <button>审批</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">审批后流水</button>
      <button @click="router.push('/knowflow/erp/warehouse')">台账更新</button>
    </section>

    <section class="guard-panel">
      <strong>审批与审计规则</strong>
      <span>调整申请必须填写原因，先提交审批；只有审批通过才更新库存余额，并同时写入调整流水和审计日志。</span>
    </section>

    <section class="workspace-grid">
      <div class="table-panel">
        <div class="panel-title">
          <strong>选择库存余额</strong>
          <span>基于台账余额创建调整申请，不在此处直接改数量。</span>
        </div>
        <div class="filter-row">
          <el-input v-model="query.keyword" placeholder="商品 / 批次 / 库位" clearable @keyup.enter="loadBalances" @clear="loadBalances" />
          <el-button type="primary" :loading="balanceLoading" @click="loadBalances">查询</el-button>
        </div>
        <KfPaginatedTable :data="balances" v-loading="balanceLoading" height="360" size="small" border @row-click="selectBalance">
          <el-table-column prop="itemCode" label="商品编码" width="120" fixed />
          <el-table-column prop="itemName" label="商品名称" min-width="155" show-overflow-tooltip />
          <el-table-column prop="warehouseName" label="仓库" min-width="125" />
          <el-table-column prop="locationCode" label="库位" width="100" />
          <el-table-column prop="lotNo" label="批次" min-width="120" />
          <el-table-column prop="onHandQty" label="现有量" width="90" />
          <el-table-column prop="availableQty" label="可用量" width="90" />
          <el-table-column label="操作" width="95" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="selectBalance(row)">调整</el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>
      </div>

      <div class="table-panel">
        <div class="panel-title">
          <strong>调整申请</strong>
          <span>创建后进入审批，审批前不影响库存台账。</span>
        </div>
        <el-form label-position="top">
          <el-form-item label="调整对象">
            <el-input :model-value="selectedBalance ? `${selectedBalance.itemCode} / ${selectedBalance.warehouseName} / ${selectedBalance.locationCode}` : '请选择库存余额'" disabled />
          </el-form-item>
          <el-form-item label="调整前现有量">
            <el-input :model-value="adjustment.beforeQty" disabled />
          </el-form-item>
          <el-form-item label="调整后现有量">
            <el-input-number v-model="adjustment.afterQty" :min="0" :precision="4" :step="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="调整原因">
            <el-input v-model="adjustment.reason" type="textarea" :rows="4" placeholder="例如：盘点复核确认盘亏、批次录入错误经主管确认、质检解冻差异修正" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitLoading" :disabled="!selectedBalance" @click="createAndSubmit">创建并提交审批</el-button>
          </el-form-item>
        </el-form>
      </div>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>调整审批</strong>
        <span>审批通过后后端会应用调整并生成 inventory_adjustment 流水。</span>
      </div>
      <el-table :data="approvals" v-loading="loading" height="330" size="small" border>
        <el-table-column prop="approvalNo" label="审批单号" min-width="165" fixed />
        <el-table-column prop="bizNo" label="调整单号" min-width="150" />
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="riskLevel" label="风险" width="90">
          <template #default="{ row }">
            <el-tag :type="row.riskLevel === 'high' ? 'danger' : 'warning'" effect="light">{{ row.riskLevel || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="approvalStatusType(row.status)" effect="light">{{ approvalStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="applicantName" label="申请人" width="120" />
        <el-table-column prop="approverName" label="审批人" width="120" />
        <el-table-column prop="comment" label="审批意见" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="success" :disabled="row.status !== 'pending'" @click="decide(row, 'approved')">通过</el-button>
            <el-button link type="danger" :disabled="row.status !== 'pending'" @click="decide(row, 'rejected')">驳回</el-button>
            <el-button link type="primary" @click="openTransactions(row)">流水</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files, Refresh, Van } from '@element-plus/icons-vue'
import {
  createInventoryAdjustment,
  decideWarehouseApproval,
  getWarehouseApprovals,
  getWarehouseInventory,
  submitInventoryAdjustment
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const loading = ref(false)
const balanceLoading = ref(false)
const submitLoading = ref(false)
const balances = ref([])
const approvals = ref([])
const selectedBalance = ref(null)
const query = reactive({
  keyword: '',
  pageNo: 1,
  pageSize: 20
})
const adjustment = reactive({
  beforeQty: 0,
  afterQty: 0,
  reason: ''
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    await Promise.all([loadBalances(), loadApprovals()])
  } finally {
    loading.value = false
  }
}

async function loadBalances() {
  balanceLoading.value = true
  try {
    const data = await getWarehouseInventory({ ...query })
    balances.value = data.records || []
    if (!selectedBalance.value && balances.value.length) {
      selectBalance(balances.value[0])
    }
  } catch (error) {
    ElMessage.error('库存余额查询失败')
  } finally {
    balanceLoading.value = false
  }
}

async function loadApprovals() {
  try {
    approvals.value = await getWarehouseApprovals({ bizType: 'inventory_adjustment' })
  } catch (error) {
    ElMessage.error('调整审批查询失败')
  }
}

function selectBalance(row) {
  selectedBalance.value = row
  adjustment.beforeQty = Number(row.onHandQty || 0)
  adjustment.afterQty = Number(row.onHandQty || 0)
  adjustment.reason = ''
}

async function createAndSubmit() {
  if (!selectedBalance.value) {
    return
  }
  if (!adjustment.reason.trim()) {
    ElMessage.warning('请填写调整原因')
    return
  }
  if (Number(adjustment.beforeQty) === Number(adjustment.afterQty)) {
    ElMessage.warning('调整前后数量不能相同')
    return
  }
  submitLoading.value = true
  try {
    const draft = await createInventoryAdjustment({
      balanceId: selectedBalance.value.id,
      afterQty: adjustment.afterQty,
      reason: adjustment.reason,
      operatorName: '仓库主管'
    })
    await submitInventoryAdjustment(draft.adjustmentNo, { operatorName: '仓库主管' })
    ElMessage.success(`调整申请已提交审批：${draft.adjustmentNo}`)
    await loadApprovals()
  } catch (error) {
    ElMessage.error('调整申请提交失败')
  } finally {
    submitLoading.value = false
  }
}

async function decide(row, decision) {
  try {
    await decideWarehouseApproval(row.approvalNo, {
      decision,
      comment: decision === 'approved' ? '审批通过，允许按调整单写入库存流水。' : '审批驳回，库存不变。',
      operatorName: '仓库审批人'
    })
    ElMessage.success(decision === 'approved' ? '审批已通过' : '审批已驳回')
    await Promise.all([loadApprovals(), loadBalances()])
  } catch (error) {
    ElMessage.error('审批处理失败')
  }
}

function openTransactions(row) {
  router.push(`/knowflow/erp/inventory-transactions?sourceBizNo=${encodeURIComponent(row.bizNo || row.approvalNo)}`)
}

function approvalStatusType(status) {
  return {
    pending: 'warning',
    approved: 'success',
    rejected: 'danger'
  }[status] || 'info'
}

function approvalStatusText(status) {
  return {
    pending: '待审批',
    approved: '已通过',
    rejected: '已驳回'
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
.guard-panel,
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

.guard-panel {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 12px 14px;
  color: #92400e;
  background: #fffbeb;
  border-color: #fde68a;
}

.guard-panel strong {
  flex-shrink: 0;
}

.guard-panel span {
  color: #78350f;
  font-size: 13px;
}

.workspace-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(360px, 0.65fr);
  gap: 12px;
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

.filter-row {
  display: grid;
  grid-template-columns: minmax(180px, 1fr) auto;
  gap: 10px;
  margin-bottom: 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .workspace-grid {
    grid-template-columns: 1fr;
  }
}
</style>
