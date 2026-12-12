import { reactive } from 'vue'

export const purchaseState = reactive({
  requests: [
    {
      requestNo: 'PR-202605-001',
      sourceType: 'shortage',
      sourceNo: 'MRP-MAT-0501',
      itemCode: 'MAT-ABS-001',
      itemName: 'ABS 原料',
      spec: '阻燃级 / 黑色',
      unit: 'kg',
      requiredQty: 1200,
      availableQty: 260,
      onOrderQty: 400,
      shortageQty: 540,
      requiredDate: '2026-05-12',
      suggestedSupplier: '华东塑化',
      requester: '计划员-林青',
      status: 'pending_order',
      linkedPoNo: 'PO-202605-001',
      remark: '来自齐套检查缺料，需覆盖 SO-202605-018。'
    },
    {
      requestNo: 'PR-202605-002',
      sourceType: 'production_order',
      sourceNo: 'MO-202605-006',
      itemCode: 'MAT-PKG-014',
      itemName: '外箱 420x280',
      spec: '五层瓦楞',
      unit: 'pcs',
      requiredQty: 3000,
      availableQty: 900,
      onOrderQty: 0,
      shortageQty: 2100,
      requiredDate: '2026-05-14',
      suggestedSupplier: '安捷包装',
      requester: '生产主管-周可',
      status: 'approved',
      linkedPoNo: '',
      remark: '生产订单开工前备料。'
    },
    {
      requestNo: 'PR-202605-003',
      sourceType: 'manual',
      sourceNo: 'MANUAL-0503',
      itemCode: 'MAT-CHEM-009',
      itemName: '清洗剂',
      spec: '20L/桶',
      unit: 'bucket',
      requiredQty: 30,
      availableQty: 8,
      onOrderQty: 0,
      shortageQty: 22,
      requiredDate: '2026-05-18',
      suggestedSupplier: '苏南化工',
      requester: '仓库主管-陈敏',
      status: 'draft',
      linkedPoNo: '',
      remark: '安全库存补充。'
    },
    {
      requestNo: 'PR-202605-004',
      sourceType: 'sales_order',
      sourceNo: 'SO-202605-021',
      itemCode: 'MAT-MOTOR-021',
      itemName: '微型电机',
      spec: '12V / 静音',
      unit: 'pcs',
      requiredQty: 600,
      availableQty: 120,
      onOrderQty: 200,
      shortageQty: 280,
      requiredDate: '2026-05-16',
      suggestedSupplier: '宁波智驱',
      requester: '销售协同-顾白',
      status: 'pending_order',
      linkedPoNo: '',
      remark: '销售订单插单需求。'
    }
  ],
  orders: [
    {
      poNo: 'PO-202605-001',
      supplier: '华东塑化',
      requestNo: 'PR-202605-001',
      requiredArrivalDate: '2026-05-10',
      buyer: '采购员-吴越',
      itemCode: 'MAT-ABS-001',
      itemName: 'ABS 原料',
      spec: '阻燃级 / 黑色',
      qty: 1000,
      unit: 'kg',
      unitPrice: 12.8,
      taxRate: 13,
      amount: 12800,
      arrivalStatus: 'partial',
      invoiceStatus: 'not_invoiced',
      paymentStatus: 'unpaid',
      inspectionStatus: 'pending',
      payableStatus: 'not_created',
      receiptNo: 'GR-202605-001',
      invoiceNo: '',
      paymentTerm: '月结30天',
      remark: '首批 600kg 已到货，剩余催交。'
    },
    {
      poNo: 'PO-202605-002',
      supplier: '安捷包装',
      requestNo: 'PR-202605-002',
      requiredArrivalDate: '2026-05-13',
      buyer: '采购员-吴越',
      itemCode: 'MAT-PKG-014',
      itemName: '外箱 420x280',
      spec: '五层瓦楞',
      qty: 3000,
      unit: 'pcs',
      unitPrice: 2.4,
      taxRate: 13,
      amount: 7200,
      arrivalStatus: 'not_arrived',
      invoiceStatus: 'not_invoiced',
      paymentStatus: 'unpaid',
      inspectionStatus: 'not_required',
      payableStatus: 'not_created',
      receiptNo: '',
      invoiceNo: '',
      paymentTerm: '货到票到30天',
      remark: '包装材料免检，到货后直接入库。'
    },
    {
      poNo: 'PO-202604-018',
      supplier: '宁波智驱',
      requestNo: '',
      requiredArrivalDate: '2026-04-28',
      buyer: '采购主管-许宁',
      itemCode: 'MAT-MOTOR-021',
      itemName: '微型电机',
      spec: '12V / 静音',
      qty: 500,
      unit: 'pcs',
      unitPrice: 18.5,
      taxRate: 13,
      amount: 9250,
      arrivalStatus: 'completed',
      invoiceStatus: 'invoiced',
      paymentStatus: 'partial_paid',
      inspectionStatus: 'passed',
      payableStatus: 'created',
      receiptNo: 'GR-202604-016',
      invoiceNo: 'INV-NB-240428',
      paymentTerm: '月结45天',
      remark: '已入库并形成应付，待尾款支付。'
    }
  ],
  receipts: [
    {
      receiptNo: 'GR-202605-001',
      poNo: 'PO-202605-001',
      supplier: '华东塑化',
      arrivalDate: '2026-05-04',
      warehouse: '原料仓',
      location: 'RM-A-03',
      lotNo: 'LOT-ABS-0504',
      itemCode: 'MAT-ABS-001',
      itemName: 'ABS 原料',
      arrivedQty: 600,
      qualifiedQty: 580,
      rejectedQty: 20,
      inspectionStatus: 'hold',
      inboundStatus: 'partial_putaway',
      inspector: '质检-乔娜',
      payableHold: '质量差异待处理',
      remark: '20kg 外包装破损，待供应商确认。'
    },
    {
      receiptNo: 'GR-202604-016',
      poNo: 'PO-202604-018',
      supplier: '宁波智驱',
      arrivalDate: '2026-04-27',
      warehouse: '电子料仓',
      location: 'EL-B-11',
      lotNo: 'LOT-MOTOR-0427',
      itemCode: 'MAT-MOTOR-021',
      itemName: '微型电机',
      arrivedQty: 500,
      qualifiedQty: 500,
      rejectedQty: 0,
      inspectionStatus: 'passed',
      inboundStatus: 'putaway',
      inspector: '质检-李曼',
      payableHold: '',
      remark: '来料检验合格，已生成库存流水。'
    }
  ],
  prices: [
    {
      id: 'SP-001',
      supplier: '华东塑化',
      itemCode: 'MAT-ABS-001',
      itemName: 'ABS 原料',
      tierQty: 1000,
      purchasePrice: 12.8,
      currency: 'CNY',
      taxRate: 13,
      effectiveDate: '2026-04-01',
      expireDate: '2026-06-30',
      lastPurchasePrice: 13.1,
      leadTimeDays: 5,
      minOrderQty: 500,
      qualityLevel: 'A',
      status: 'active'
    },
    {
      id: 'SP-002',
      supplier: '安捷包装',
      itemCode: 'MAT-PKG-014',
      itemName: '外箱 420x280',
      tierQty: 3000,
      purchasePrice: 2.4,
      currency: 'CNY',
      taxRate: 13,
      effectiveDate: '2026-03-15',
      expireDate: '2026-09-30',
      lastPurchasePrice: 2.45,
      leadTimeDays: 4,
      minOrderQty: 1000,
      qualityLevel: 'B',
      status: 'active'
    },
    {
      id: 'SP-003',
      supplier: '宁波智驱',
      itemCode: 'MAT-MOTOR-021',
      itemName: '微型电机',
      tierQty: 500,
      purchasePrice: 18.5,
      currency: 'CNY',
      taxRate: 13,
      effectiveDate: '2026-01-01',
      expireDate: '2026-12-31',
      lastPurchasePrice: 18.9,
      leadTimeDays: 12,
      minOrderQty: 200,
      qualityLevel: 'A',
      status: 'active'
    }
  ],
  reconciliations: [
    {
      reconciliationNo: 'REC-202605-001',
      supplier: '华东塑化',
      poNo: 'PO-202605-001',
      receiptNo: 'GR-202605-001',
      invoiceNo: '',
      payableAmount: 7424,
      invoiceAmount: 0,
      differenceAmount: 256,
      writeOffStatus: 'pending',
      payableStatus: 'blocked',
      paymentPlanDate: '2026-06-10',
      owner: '财务-沈琳',
      status: 'checking',
      remark: '合格数量 580kg，质量扣款待确认，暂缓应付。'
    },
    {
      reconciliationNo: 'REC-202604-006',
      supplier: '宁波智驱',
      poNo: 'PO-202604-018',
      receiptNo: 'GR-202604-016',
      invoiceNo: 'INV-NB-240428',
      payableAmount: 10452.5,
      invoiceAmount: 10452.5,
      differenceAmount: 0,
      writeOffStatus: 'matched',
      payableStatus: 'created',
      paymentPlanDate: '2026-06-12',
      owner: '财务-沈琳',
      status: 'confirmed',
      remark: '订单、入库、发票金额一致，已进入应付。'
    }
  ]
})

export const suppliers = ['华东塑化', '安捷包装', '苏南化工', '宁波智驱']
export const warehouses = ['原料仓', '电子料仓', '包材仓', '质检暂存仓']
export const purchaseItems = [
  { itemCode: 'MAT-ABS-001', itemName: 'ABS 原料', spec: '阻燃级 / 黑色', unit: 'kg' },
  { itemCode: 'MAT-PKG-014', itemName: '外箱 420x280', spec: '五层瓦楞', unit: 'pcs' },
  { itemCode: 'MAT-CHEM-009', itemName: '清洗剂', spec: '20L/桶', unit: 'bucket' },
  { itemCode: 'MAT-MOTOR-021', itemName: '微型电机', spec: '12V / 静音', unit: 'pcs' }
]

const sequenceMap = {
  PR: 5,
  PO: 3,
  GR: 2,
  SP: 4,
  REC: 2
}

export function nextPurchaseNo(type) {
  sequenceMap[type] = (sequenceMap[type] || 1) + 1
  const value = String(sequenceMap[type]).padStart(3, '0')
  if (type === 'SP') return `SP-${value}`
  return `${type}-202605-${value}`
}

export function upsertByKey(rows, row, key) {
  const index = rows.findIndex(item => item[key] === row[key])
  if (index >= 0) {
    rows.splice(index, 1, { ...row })
    return
  }
  rows.unshift({ ...row })
}

export function cloneRow(row) {
  return JSON.parse(JSON.stringify(row))
}

export function fillItemFields(target, itemCode) {
  const item = purchaseItems.find(row => row.itemCode === itemCode)
  if (!item) return
  target.itemCode = item.itemCode
  target.itemName = item.itemName
  target.spec = item.spec
  target.unit = item.unit
}
