import { reactive } from 'vue'

export const productionState = reactive({
  productionOrders: [
    {
      productionOrderNo: 'MO-202605-001',
      sourceSalesOrder: 'SO-202605-018',
      sourceOrderPoolNo: 'SO-202605-018',
      readinessStatus: '可排产',
      customer: '杭州启明',
      productCode: 'FG-PUMP-120',
      productName: '智能循环泵 P120',
      plannedQty: 240,
      completedQty: 120,
      unit: '台',
      bomVersion: 'BOM-V3.2',
      routing: 'ROUTE-PUMP-A',
      plannedStart: '2026-05-06',
      plannedFinish: '2026-05-12',
      status: 'released',
      workOrderCount: 3,
      remark: '订单池齐套通过后下达，优先保障交期。'
    },
    {
      productionOrderNo: 'MO-202605-002',
      sourceSalesOrder: 'SO-202605-021',
      sourceOrderPoolNo: 'SO-202605-021',
      readinessStatus: '有风险',
      customer: '苏州新锐',
      productCode: 'FG-MOTOR-88',
      productName: '静音微型电机 M88',
      plannedQty: 600,
      completedQty: 0,
      unit: '件',
      bomVersion: 'BOM-V1.8',
      routing: 'ROUTE-MOTOR-B',
      plannedStart: '2026-05-08',
      plannedFinish: '2026-05-16',
      status: 'ready',
      workOrderCount: 2,
      remark: '齐套检查存在低库存风险，已由计划员确认后进入生产订单。'
    },
    {
      productionOrderNo: 'MO-202605-003',
      sourceSalesOrder: 'SO-202605-024',
      sourceOrderPoolNo: 'SO-202605-024',
      readinessStatus: '可排产',
      customer: '宁波蓝海',
      productCode: 'FG-COVER-42',
      productName: '控制器外壳 C42',
      plannedQty: 1200,
      completedQty: 1200,
      unit: '件',
      bomVersion: 'BOM-V2.1',
      routing: 'ROUTE-COVER-C',
      plannedStart: '2026-05-02',
      plannedFinish: '2026-05-05',
      status: 'completed',
      workOrderCount: 3,
      remark: '已完成末工序报工，等待完工入库确认。'
    }
  ],
  workOrders: [
    {
      workOrderNo: 'WO-202605-001-010',
      productionOrderNo: 'MO-202605-001',
      operationNo: '010',
      operation: '注塑成型',
      resource: '注塑车间 / IMM-08',
      plannedQty: 240,
      reportedQty: 240,
      plannedStart: '2026-05-06 08:00',
      plannedFinish: '2026-05-07 18:00',
      status: 'completed',
      qualityGate: '首件检验通过',
      operator: '班组一'
    },
    {
      workOrderNo: 'WO-202605-001-020',
      productionOrderNo: 'MO-202605-001',
      operationNo: '020',
      operation: '喷涂',
      resource: '喷涂线 / PAINT-02',
      plannedQty: 240,
      reportedQty: 120,
      plannedStart: '2026-05-08 08:00',
      plannedFinish: '2026-05-09 18:00',
      status: 'processing',
      qualityGate: '过程抽检',
      operator: '喷涂组'
    },
    {
      workOrderNo: 'WO-202605-001-030',
      productionOrderNo: 'MO-202605-001',
      operationNo: '030',
      operation: '总装测试',
      resource: '总装线 / ASM-03',
      plannedQty: 240,
      reportedQty: 0,
      plannedStart: '2026-05-10 08:00',
      plannedFinish: '2026-05-12 18:00',
      status: 'waiting',
      qualityGate: '成品检验',
      operator: '总装组'
    },
    {
      workOrderNo: 'WO-202605-002-010',
      productionOrderNo: 'MO-202605-002',
      operationNo: '010',
      operation: '绕线',
      resource: '电机线 / COIL-01',
      plannedQty: 600,
      reportedQty: 0,
      plannedStart: '2026-05-08 08:00',
      plannedFinish: '2026-05-11 18:00',
      status: 'released',
      qualityGate: '过程检验',
      operator: '电机组'
    },
    {
      workOrderNo: 'WO-202605-003-030',
      productionOrderNo: 'MO-202605-003',
      operationNo: '030',
      operation: '终检包装',
      resource: '包装线 / PKG-01',
      plannedQty: 1200,
      reportedQty: 1200,
      plannedStart: '2026-05-05 08:00',
      plannedFinish: '2026-05-05 18:00',
      status: 'completed',
      qualityGate: '成品检验通过',
      operator: '包装组'
    }
  ],
  reports: [
    {
      reportNo: 'REP-202605-001',
      workOrderNo: 'WO-202605-001-010',
      productionOrderNo: 'MO-202605-001',
      operation: '注塑成型',
      operator: '陈立',
      reportTime: '2026-05-07 17:45',
      goodQty: 240,
      badQty: 6,
      laborHours: 18,
      equipment: 'IMM-08',
      exceptionReason: '换模后首批飞边，已隔离不良品。',
      qualityStatus: 'passed',
      status: 'confirmed'
    },
    {
      reportNo: 'REP-202605-002',
      workOrderNo: 'WO-202605-001-020',
      productionOrderNo: 'MO-202605-001',
      operation: '喷涂',
      operator: '王敏',
      reportTime: '2026-05-08 18:20',
      goodQty: 120,
      badQty: 4,
      laborHours: 9.5,
      equipment: 'PAINT-02',
      exceptionReason: '色差轻微，质检复核后放行。',
      qualityStatus: 'pending',
      status: 'submitted'
    },
    {
      reportNo: 'REP-202605-003',
      workOrderNo: 'WO-202605-003-030',
      productionOrderNo: 'MO-202605-003',
      operation: '终检包装',
      operator: '赵茜',
      reportTime: '2026-05-05 18:10',
      goodQty: 1200,
      badQty: 12,
      laborHours: 10,
      equipment: 'PKG-01',
      exceptionReason: '',
      qualityStatus: 'passed',
      status: 'confirmed'
    }
  ],
  receipts: [
    {
      receiptNo: 'FGR-202605-001',
      productionOrderNo: 'MO-202605-003',
      sourceReportNo: 'REP-202605-003',
      productCode: 'FG-COVER-42',
      productName: '控制器外壳 C42',
      lotNo: 'LOT-FG-COVER-0505',
      completedQty: 1200,
      warehouse: '成品仓',
      location: 'FG-A-02',
      qualityResult: 'passed',
      receiptStatus: 'pending_inventory',
      receiptDate: '2026-05-05',
      owner: '仓库员-陆晨',
      remark: '生产已完工，入库确认后由库存单据更新台账。'
    }
  ]
})

const sequenceMap = {
  MO: 3,
  WO: 6,
  REP: 3,
  FGR: 1
}

export const productionStatusOptions = [
  { label: '待下达', value: 'ready' },
  { label: '已下达', value: 'released' },
  { label: '生产中', value: 'processing' },
  { label: '已完成', value: 'completed' },
  { label: '已取消', value: 'cancelled' }
]

export const workOrderStatusOptions = [
  { label: '待开工', value: 'waiting' },
  { label: '已下达', value: 'released' },
  { label: '生产中', value: 'processing' },
  { label: '已完成', value: 'completed' },
  { label: '异常暂停', value: 'paused' }
]

export const reportQualityOptions = [
  { label: '待质检', value: 'pending' },
  { label: '合格', value: 'passed' },
  { label: '不合格', value: 'failed' },
  { label: '让步放行', value: 'concession' }
]

export const receiptStatusOptions = [
  { label: '待入库确认', value: 'draft' },
  { label: '待库存联动', value: 'pending_inventory' },
  { label: '已入库', value: 'completed' },
  { label: '质检冻结', value: 'quality_hold' }
]

export const productionItems = [
  {
    productCode: 'FG-PUMP-120',
    productName: '智能循环泵 P120',
    unit: '台',
    bomVersion: 'BOM-V3.2',
    routing: 'ROUTE-PUMP-A'
  },
  {
    productCode: 'FG-MOTOR-88',
    productName: '静音微型电机 M88',
    unit: '件',
    bomVersion: 'BOM-V1.8',
    routing: 'ROUTE-MOTOR-B'
  },
  {
    productCode: 'FG-COVER-42',
    productName: '控制器外壳 C42',
    unit: '件',
    bomVersion: 'BOM-V2.1',
    routing: 'ROUTE-COVER-C'
  }
]

export const operationsByRouting = {
  'ROUTE-PUMP-A': [
    { operationNo: '010', operation: '注塑成型', resource: '注塑车间 / IMM-08' },
    { operationNo: '020', operation: '喷涂', resource: '喷涂线 / PAINT-02' },
    { operationNo: '030', operation: '总装测试', resource: '总装线 / ASM-03' }
  ],
  'ROUTE-MOTOR-B': [
    { operationNo: '010', operation: '绕线', resource: '电机线 / COIL-01' },
    { operationNo: '020', operation: '装配测试', resource: '电机线 / TEST-02' }
  ],
  'ROUTE-COVER-C': [
    { operationNo: '010', operation: '注塑', resource: '注塑车间 / IMM-03' },
    { operationNo: '020', operation: '修边', resource: '后处理 / TRIM-01' },
    { operationNo: '030', operation: '终检包装', resource: '包装线 / PKG-01' }
  ]
}

export function nextProductionNo(type) {
  sequenceMap[type] = (sequenceMap[type] || 0) + 1
  return `${type}-202605-${String(sequenceMap[type]).padStart(3, '0')}`
}

export function cloneRow(row) {
  return JSON.parse(JSON.stringify(row))
}

export function upsertByKey(rows, row, key) {
  const index = rows.findIndex(item => item[key] === row[key])
  if (index >= 0) {
    rows.splice(index, 1, { ...row })
    return
  }
  rows.unshift({ ...row })
}

export function fillProductFields(target, productCode) {
  const item = productionItems.find(row => row.productCode === productCode)
  if (!item) return
  target.productCode = item.productCode
  target.productName = item.productName
  target.unit = item.unit
  target.bomVersion = item.bomVersion
  target.routing = item.routing
}

export function productionStatusText(value) {
  return productionStatusOptions.find(item => item.value === value)?.label || value || '-'
}

export function workOrderStatusText(value) {
  return workOrderStatusOptions.find(item => item.value === value)?.label || value || '-'
}

export function qualityStatusText(value) {
  return reportQualityOptions.find(item => item.value === value)?.label || value || '-'
}

export function receiptStatusText(value) {
  return receiptStatusOptions.find(item => item.value === value)?.label || value || '-'
}

export function statusTag(value) {
  return {
    ready: 'info',
    waiting: 'info',
    released: 'primary',
    processing: 'warning',
    completed: 'success',
    cancelled: 'info',
    paused: 'danger',
    submitted: 'warning',
    confirmed: 'success',
    draft: 'info',
    pending: 'warning',
    pending_inventory: 'warning',
    passed: 'success',
    failed: 'danger',
    concession: 'warning',
    quality_hold: 'danger'
  }[value] || 'info'
}

export function createWorkOrdersFromProductionOrder(order) {
  const operations = operationsByRouting[order.routing] || []
  if (!operations.length) return []
  const existing = productionState.workOrders.filter(row => row.productionOrderNo === order.productionOrderNo)
  if (existing.length) return existing

  const rows = operations.map(operation => ({
    workOrderNo: `WO-${order.productionOrderNo.replace('MO-', '')}-${operation.operationNo}`,
    productionOrderNo: order.productionOrderNo,
    operationNo: operation.operationNo,
    operation: operation.operation,
    resource: operation.resource,
    plannedQty: order.plannedQty,
    reportedQty: 0,
    plannedStart: `${order.plannedStart} 08:00`,
    plannedFinish: `${order.plannedFinish} 18:00`,
    status: 'released',
    qualityGate: operation.operationNo === operations[operations.length - 1].operationNo ? '成品检验' : '过程检验',
    operator: '待派工'
  }))
  productionState.workOrders.unshift(...rows)
  order.status = 'released'
  order.workOrderCount = rows.length
  return rows
}

export function refreshWorkOrderProgress(workOrderNo) {
  const workOrder = productionState.workOrders.find(row => row.workOrderNo === workOrderNo)
  if (!workOrder) return
  const reports = productionState.reports.filter(row => row.workOrderNo === workOrderNo)
  workOrder.reportedQty = reports.reduce((sum, row) => sum + Number(row.goodQty || 0), 0)
  if (workOrder.reportedQty >= workOrder.plannedQty) {
    workOrder.status = 'completed'
  } else if (workOrder.reportedQty > 0) {
    workOrder.status = 'processing'
  }
  refreshProductionProgress(workOrder.productionOrderNo)
}

export function refreshProductionProgress(productionOrderNo) {
  const order = productionState.productionOrders.find(row => row.productionOrderNo === productionOrderNo)
  if (!order) return
  const workOrders = productionState.workOrders.filter(row => row.productionOrderNo === productionOrderNo)
  const lastWorkOrder = workOrders
    .slice()
    .sort((a, b) => String(a.operationNo).localeCompare(String(b.operationNo)))
    .at(-1)
  order.completedQty = lastWorkOrder ? Number(lastWorkOrder.reportedQty || 0) : 0
  if (order.completedQty >= order.plannedQty) {
    order.status = 'completed'
  } else if (workOrders.some(row => row.status === 'processing' || row.reportedQty > 0)) {
    order.status = 'processing'
  } else if (workOrders.length) {
    order.status = 'released'
  }
}

export function createReceiptFromProductionOrder(order) {
  const existing = productionState.receipts.find(row => row.productionOrderNo === order.productionOrderNo)
  if (existing) return existing
  const receipt = {
    receiptNo: nextProductionNo('FGR'),
    productionOrderNo: order.productionOrderNo,
    sourceReportNo: '',
    productCode: order.productCode,
    productName: order.productName,
    lotNo: `LOT-${order.productCode.replace(/^FG-/, '')}-NEW`,
    completedQty: order.completedQty || order.plannedQty,
    warehouse: '成品仓',
    location: 'FG-A-01',
    qualityResult: 'pending',
    receiptStatus: 'draft',
    receiptDate: '2026-05-04',
    owner: '仓库员-陆晨',
    remark: `由生产订单 ${order.productionOrderNo} 生成。`
  }
  productionState.receipts.unshift(receipt)
  return receipt
}
