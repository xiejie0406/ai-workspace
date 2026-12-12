<template>
  <div class="warehouse-subpage">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>调拨单</h1>
        <p>调拨不直接改库存余额，先形成转出和转入单据，再通过出库、入库和流水完成跨仓移动。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Van" @click="router.push('/knowflow/erp/warehouse')">库存台账</el-button>
        <el-button :icon="Files" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button :icon="Refresh" @click="resetRows">恢复示例</el-button>
        <el-button type="primary" :icon="Plus" @click="addTransfer">新建调拨</el-button>
      </div>
    </header>

    <section class="flow-strip">
      <button @click="router.push('/knowflow/erp/available-quantity')">可用量检查</button>
      <button class="active">调拨申请</button>
      <button @click="router.push('/knowflow/erp/outbound-orders')">调拨转出</button>
      <button @click="router.push('/knowflow/erp/inbound-orders')">调拨转入</button>
      <button @click="router.push('/knowflow/erp/inventory-transactions')">流水追溯</button>
    </section>

    <section class="table-panel">
      <div class="panel-title">
        <strong>调拨单列表</strong>
        <span>第一版使用前端轻量草稿表达业务关系；执行动作复用现有入库单和出库单接口。</span>
      </div>
      <KfPaginatedTable :data="rows" height="520" size="small" border>
        <el-table-column prop="transferNo" label="调拨单号" min-width="160" fixed />
        <el-table-column prop="itemCode" label="商品编码" width="125" />
        <el-table-column prop="itemName" label="商品名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="fromWarehouseName" label="调出仓" min-width="130" />
        <el-table-column prop="toWarehouseName" label="调入仓" min-width="130" />
        <el-table-column prop="transferQty" label="数量" width="90" />
        <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="outboundNo" label="转出单" min-width="145" />
        <el-table-column prop="inboundNo" label="转入单" min-width="145" />
        <el-table-column prop="auditNote" label="审计说明" min-width="260" show-overflow-tooltip />
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 'draft'" @click="submit(row)">提交</el-button>
            <el-button link type="success" :disabled="row.status !== 'pending_approval'" @click="approve(row)">审批</el-button>
            <el-button link type="warning" :disabled="row.status !== 'approved'" @click="generateDocuments(row)">生成单据</el-button>
            <el-button link type="primary" :disabled="!row.outboundNo" @click="openOutbound(row)">转出</el-button>
            <el-button link type="primary" :disabled="!row.inboundNo" @click="openInbound(row)">转入</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files, Plus, Refresh, Van } from '@element-plus/icons-vue'
import { createInboundOrder, createOutboundOrder } from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const seedRows = [
  {
    transferNo: 'TR-202605-001',
    itemCode: 'P1001',
    itemName: 'M8 不锈钢螺丝',
    fromWarehouseCode: 'WH-EAST-FG',
    fromWarehouseName: '华东成品仓',
    toWarehouseCode: 'WH-SOUTH-FG',
    toWarehouseName: '华南成品仓',
    transferQty: 80,
    reason: '华南销售订单备货',
    status: 'pending_approval',
    outboundNo: '',
    inboundNo: '',
    auditNote: '已提交主管审批，审批通过后生成调拨转出和调拨转入单。'
  },
  {
    transferNo: 'TR-202605-002',
    itemCode: 'MAT-001',
    itemName: '生产用紧固件套包',
    fromWarehouseCode: 'WH-EAST-RM',
    fromWarehouseName: '华东原料仓',
    toWarehouseCode: 'WH-EAST-WIP',
    toWarehouseName: '华东线边仓',
    transferQty: 120,
    reason: '生产线备料',
    status: 'approved',
    outboundNo: '',
    inboundNo: '',
    auditNote: '审批已通过，等待生成出入库单据。'
  }
]
const rows = ref(seedRows.map(row => ({ ...row })))

const totalQty = computed(() => rows.value.reduce((total, row) => total + Number(row.transferQty || 0), 0))

function resetRows() {
  rows.value = seedRows.map(row => ({ ...row }))
}

function addTransfer() {
  rows.value.unshift({
    transferNo: `TR-${Date.now().toString().slice(-8)}`,
    itemCode: 'P1001',
    itemName: 'M8 不锈钢螺丝',
    fromWarehouseCode: 'WH-EAST-FG',
    fromWarehouseName: '华东成品仓',
    toWarehouseCode: 'WH-SOUTH-FG',
    toWarehouseName: '华南成品仓',
    transferQty: 50,
    reason: '跨仓补货',
    status: 'draft',
    outboundNo: '',
    inboundNo: '',
    auditNote: '草稿已创建，提交审批前不会影响库存。'
  })
}

function submit(row) {
  row.status = 'pending_approval'
  row.auditNote = '已提交主管审批，暂不生成库存流水。'
  ElMessage.success('调拨单已提交审批')
}

function approve(row) {
  row.status = 'approved'
  row.auditNote = '审批通过，可生成转出和转入单据。'
  ElMessage.success('调拨审批已通过')
}

async function generateDocuments(row) {
  try {
    const suffix = row.transferNo.replaceAll('-', '')
    await createOutboundOrder({
      outboundNo: `OUT-${suffix}`,
      sourceOrderNo: row.transferNo,
      customerName: row.toWarehouseName,
      warehouseCode: row.fromWarehouseCode,
      lines: [{ itemCode: row.itemCode, itemName: row.itemName, qty: row.transferQty }],
      operatorName: '仓库主管'
    })
    await createInboundOrder({
      inboundNo: `IN-${suffix}`,
      sourceOrderNo: row.transferNo,
      supplierName: row.fromWarehouseName,
      warehouseCode: row.toWarehouseCode,
      qualityRequired: false,
      lines: [{ itemCode: row.itemCode, itemName: row.itemName, qty: row.transferQty, lotNo: `TRLOT${Date.now()}` }],
      operatorName: '仓库主管'
    })
    row.outboundNo = `OUT-${suffix}`
    row.inboundNo = `IN-${suffix}`
    row.status = 'processing'
    row.auditNote = '已生成转出和转入单据，库存变动将由出入库流程写入流水。'
    ElMessage.success('调拨出入库单据已生成')
  } catch (error) {
    ElMessage.error('调拨单据生成失败')
  }
}

function openOutbound(row) {
  router.push(`/knowflow/erp/outbound-orders?source=${encodeURIComponent(row.outboundNo)}`)
}

function openInbound(row) {
  router.push(`/knowflow/erp/inbound-orders?source=${encodeURIComponent(row.inboundNo)}`)
}

function countByStatus(status) {
  return rows.value.filter(row => row.status === status).length
}

function formatQty(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function statusType(status) {
  return {
    draft: 'info',
    pending_approval: 'warning',
    approved: 'success',
    processing: 'primary',
    completed: 'success'
  }[status] || 'info'
}

function statusText(status) {
  return {
    draft: '草稿',
    pending_approval: '待审批',
    approved: '已审批',
    processing: '执行中',
    completed: '已完成'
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

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
