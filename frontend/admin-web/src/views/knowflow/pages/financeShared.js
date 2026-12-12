export const receivableFallback = [
  {
    id: 1,
    customerName: '华南客户 A',
    sourceNo: 'SO-24018',
    invoiceNo: 'INV-240511',
    dueDate: '2026-04-26',
    amount: '￥126,000',
    receivedAmount: '￥100,000',
    unpaidAmount: '￥26,000',
    ageDays: 35,
    status: '逾期'
  },
  {
    id: 2,
    customerName: '华东客户 B',
    sourceNo: 'SO-24019',
    invoiceNo: '待开票',
    dueDate: '2026-05-08',
    amount: '￥86,000',
    receivedAmount: '￥20,000',
    unpaidAmount: '￥66,000',
    ageDays: 12,
    status: '待开票'
  }
]

export const payableFallback = [
  {
    id: 1,
    supplierName: 'ABS 供应商',
    sourceNo: 'PO-8821',
    invoiceNo: 'PINV-8812',
    dueDate: '2026-05-06',
    amount: '￥72,400',
    paidAmount: '￥20,000',
    unpaidAmount: '￥52,400',
    paymentTerm: '月结 30 天',
    status: '待审批'
  },
  {
    id: 2,
    supplierName: '五金供应商',
    sourceNo: 'PO-8825',
    invoiceNo: '待收票',
    dueDate: '2026-05-18',
    amount: '￥41,200',
    paidAmount: '￥0',
    unpaidAmount: '￥41,200',
    paymentTerm: '票到 15 天',
    status: '待收票'
  }
]

export const cashflowFallback = [
  {
    id: 1,
    cashflowNo: 'BK-20260501001',
    counterparty: '华南客户 A',
    direction: '收款',
    amount: '￥26,000',
    occurredDate: '2026-05-01',
    summary: '销售订单尾款',
    matchedDocumentNo: 'SO-24018',
    matchConfidence: '98%',
    differenceAmount: '￥0',
    status: '可核销'
  },
  {
    id: 2,
    cashflowNo: 'BK-20260502004',
    counterparty: 'ABS 供应商',
    direction: '付款',
    amount: '￥52,400',
    occurredDate: '2026-05-02',
    summary: '采购订单付款',
    matchedDocumentNo: 'PO-8821',
    matchConfidence: '91%',
    differenceAmount: '￥0',
    status: '需确认'
  }
]

export const invoiceFallback = [
  {
    id: 1,
    invoiceNo: 'INV-240511',
    counterparty: '华南客户 A',
    invoiceType: '销项',
    amount: '￥126,000',
    issueDate: '2026-04-01',
    status: '已开票',
    linkedDocumentNo: 'SO-24018',
    riskNote: '正常'
  },
  {
    id: 2,
    invoiceNo: 'PINV-8812',
    counterparty: 'ABS 供应商',
    invoiceType: '进项',
    amount: '￥72,400',
    issueDate: '2026-04-25',
    status: '已收票',
    linkedDocumentNo: 'PO-8821',
    riskNote: '付款前需完成核销'
  }
]

export const reconciliationFallback = [
  {
    reconciliationId: 1,
    reconciliationNo: 'REC-202605-001',
    reconciliationType: '收款核销',
    status: 'pending_review',
    totalAmount: '￥26,000',
    differenceAmount: '￥0',
    differenceReason: '',
    operatorName: '财务会计',
    cashflowNos: ['BK-20260501001'],
    riskFlags: [],
    auditNote: 'AI 匹配高置信度，待人工复核确认。',
    availableActions: ['save', 'submit', 'reject', 'cancel'],
    lines: [
      {
        id: 1,
        lineType: 'cashflow',
        sourceNo: 'BK-20260501001',
        sourceName: '华南客户 A',
        amount: '￥26,000',
        matchConfidence: '98%',
        differenceAmount: '￥0',
        note: '银行流水'
      },
      {
        id: 2,
        lineType: 'receivable',
        sourceNo: 'SO-24018',
        sourceName: '华南客户 A',
        amount: '￥26,000',
        matchConfidence: '98%',
        differenceAmount: '￥0',
        note: '应收尾款'
      }
    ],
    auditLogs: []
  }
]

export const riskFallback = [
  {
    id: 1,
    riskType: '逾期应收',
    counterparty: '华南客户 A',
    sourceNo: 'SO-24018',
    amount: '￥26,000',
    level: '中',
    suggestion: '生成催收提醒并同步销售负责人。',
    owner: '应收会计'
  },
  {
    id: 2,
    riskType: '重复付款',
    counterparty: 'ABS 供应商',
    sourceNo: 'PO-8821',
    amount: '￥52,400',
    level: '高',
    suggestion: '付款前必须完成人工复核和审批确认。',
    owner: '财务主管'
  }
]

export function statusTag(status) {
  const text = String(status || '')
  if (text.includes('逾期') || text.includes('风险') || text.includes('驳回')) return 'danger'
  if (text.includes('待') || text.includes('需') || text.includes('pending')) return 'warning'
  if (text.includes('已') || text.includes('可') || text.includes('confirmed')) return 'success'
  return 'info'
}

export function riskTag(level) {
  if (level === '高') return 'danger'
  if (level === '中') return 'warning'
  return 'info'
}

export function reconciliationTag(status) {
  if (status === 'confirmed' || status === '已确认') return 'success'
  if (status === 'pending_approval') return 'danger'
  if (status === 'pending_review') return 'warning'
  if (status === 'rejected' || status === 'cancelled') return 'info'
  return 'primary'
}

export function formatList(value) {
  if (!value) return ''
  if (Array.isArray(value)) return value.join('、')
  return String(value)
}

export function apiErrorMessage(error, fallback) {
  return error?.response?.data?.message || error?.response?.data?.error || error?.message || fallback
}

export function parseMoney(value) {
  const number = Number(String(value || '').replace(/[^\d.-]/g, ''))
  return Number.isFinite(number) ? number : 0
}

export function moneyText(value) {
  return `￥${Math.round(value).toLocaleString('zh-CN')}`
}
