import { requireDemoMode } from '@/components/knowflow/demoMode'
import { getQuote, getQuotes } from '@/api/knowflow/erpQuoteAssistant.js'
import {
  cancelSalesOrderDraft,
  confirmSalesOrderDraft,
  getSalesOrderDraft,
  getSalesOrderDrafts,
  pushSalesOrderDraftToOrderPool
} from '@/api/knowflow/erpSalesOrderDraft.js'

const today = '2026-05-04'

const localOrders = [
  {
    id: 9001,
    salesOrderNo: 'SO-20260504-001',
    quoteId: 301,
    quoteNo: 'QT-202605-018',
    customerName: '华南智造有限公司',
    currency: 'CNY',
    totalAmount: 186400,
    paymentTerms: '30% 预付款，发货前付清尾款',
    deliveryTerms: '华南仓发货',
    orderStatus: 'confirmed',
    orderDate: today,
    dueDate: '2026-05-20',
    productionStatus: '待排产',
    deliveryStatus: '待发货',
    invoiceStatus: '未开票',
    paymentStatus: '部分收款',
    lines: [
      {
        id: 1,
        lineNo: 1,
        productCode: 'KF-MOTOR-220',
        productName: '伺服电机 220V',
        customerPartNo: 'HN-M220',
        quantity: 120,
        unit: 'pcs',
        requiredDeliveryDate: '2026-05-20',
        unitPrice: 980,
        lineAmount: 117600
      },
      {
        id: 2,
        lineNo: 2,
        productCode: 'KF-CTRL-16',
        productName: '16 路控制板',
        customerPartNo: 'HN-C16',
        quantity: 80,
        unit: 'pcs',
        requiredDeliveryDate: '2026-05-18',
        unitPrice: 860,
        lineAmount: 68800
      }
    ],
    auditLogs: [
      { id: 1, action: 'accept_quote', operatorName: 'sales', createdAt: '2026-05-03T10:20:00' },
      { id: 2, action: 'confirm_sales_order_draft', operatorName: 'sales', createdAt: '2026-05-04T09:10:00' }
    ],
    planningOrders: []
  },
  {
    id: 9002,
    salesOrderNo: 'SO-20260504-002',
    quoteId: 302,
    quoteNo: 'QT-202605-021',
    customerName: '东部设备集团',
    currency: 'CNY',
    totalAmount: 94500,
    paymentTerms: '月结 30 天',
    deliveryTerms: '上海仓自提',
    orderStatus: 'pushed_to_pool',
    orderDate: '2026-05-02',
    dueDate: '2026-05-16',
    productionStatus: '已入订单池',
    deliveryStatus: '部分发货',
    invoiceStatus: '部分开票',
    paymentStatus: '未收款',
    lines: [
      {
        id: 3,
        lineNo: 1,
        productCode: 'KF-SENSOR-A12',
        productName: '工业传感器 A12',
        customerPartNo: 'ED-S-A12',
        quantity: 300,
        unit: 'pcs',
        requiredDeliveryDate: '2026-05-16',
        unitPrice: 315,
        lineAmount: 94500
      }
    ],
    auditLogs: [
      { id: 3, action: 'accept_quote', operatorName: 'sales', createdAt: '2026-05-01T15:42:00' },
      { id: 4, action: 'push_sales_order_draft_to_order_pool', operatorName: 'planning', createdAt: '2026-05-02T11:18:00' }
    ],
    planningOrders: [
      { id: 1, orderNo: 'SO-20260504-002-01', productCode: 'KF-SENSOR-A12', qty: '300 pcs' }
    ]
  }
]

const localRfqInquiries = [
  {
    id: 7001,
    rfqNo: 'RFQ-20260504-001',
    customerName: '华南智造有限公司',
    sourceName: 'HN-RFQ-20260504.xlsx',
    sourceType: 'Excel',
    demandLineCount: 2,
    recognitionStatus: '已识别',
    unmatchedCount: 0,
    targetQuoteId: 301,
    targetQuoteNo: 'QT-202605-018',
    quoteStatus: '已接受',
    aiTaskNo: 'AI-RFQ-0261',
    createdAt: '2026-05-04T09:02:00'
  },
  {
    id: 7002,
    rfqNo: 'RFQ-20260503-006',
    customerName: '北方自动化股份',
    sourceName: '客户邮件正文',
    sourceType: '邮件',
    demandLineCount: 4,
    recognitionStatus: '待复核',
    unmatchedCount: 1,
    targetQuoteId: 0,
    targetQuoteNo: '',
    quoteStatus: '待生成',
    aiTaskNo: 'AI-RFQ-0255',
    createdAt: '2026-05-03T16:40:00'
  }
]

const localDeliveries = [
  {
    id: 8101,
    deliveryNo: 'DN-20260504-001',
    salesOrderId: 9002,
    salesOrderNo: 'SO-20260504-002',
    customerName: '东部设备集团',
    warehouse: '上海成品仓',
    batchNo: 'LOT-20260502-A12',
    shippedQty: 180,
    unit: 'pcs',
    logisticsCompany: '顺丰速运',
    trackingNo: 'SF12026050488',
    signStatus: '运输中',
    shippedAt: '2026-05-04 10:35',
    expectedArrival: '2026-05-06',
    lines: [
      { productCode: 'KF-SENSOR-A12', productName: '工业传感器 A12', batchNo: 'LOT-20260502-A12', quantity: 180, unit: 'pcs' }
    ]
  },
  {
    id: 8102,
    deliveryNo: 'DN-20260503-004',
    salesOrderId: 9001,
    salesOrderNo: 'SO-20260504-001',
    customerName: '华南智造有限公司',
    warehouse: '华南成品仓',
    batchNo: 'LOT-20260503-M220',
    shippedQty: 40,
    unit: 'pcs',
    logisticsCompany: '德邦物流',
    trackingNo: 'DB6050300421',
    signStatus: '已签收',
    shippedAt: '2026-05-03 14:20',
    expectedArrival: '2026-05-04',
    signedAt: '2026-05-04 15:18',
    lines: [
      { productCode: 'KF-MOTOR-220', productName: '伺服电机 220V', batchNo: 'LOT-20260503-M220', quantity: 40, unit: 'pcs' }
    ]
  }
]

export async function fetchRfqInquiries(params = {}) {
  try {
    const quotes = await getQuotes({ keyword: params.keyword || undefined })
    const rows = await Promise.all(
      quotes.slice(0, 8).map(async quote => {
        try {
          const overview = await getQuote(quote.id)
          return quoteToRfqInquiry(overview.quote || quote, overview)
        } catch (error) {
    requireDemoMode(error)
          return quoteToRfqInquiry(quote)
        }
      })
    )
    return filterRows(rows.length ? rows : localRfqInquiries, params, ['rfqNo', 'customerName', 'sourceName', 'targetQuoteNo'])
  } catch (error) {
    requireDemoMode(error)
    return filterRows(localRfqInquiries, params, ['rfqNo', 'customerName', 'sourceName', 'targetQuoteNo'])
  }
}

export async function fetchSalesOrders(params = {}) {
  try {
    const drafts = await getSalesOrderDrafts({
      keyword: params.keyword || undefined,
      status: params.status || undefined,
      quoteId: params.quoteId || undefined
    })
    const rows = drafts.map(draftToSalesOrder)
    return filterRows(rows.length ? rows : localOrders, params, ['salesOrderNo', 'quoteNo', 'customerName'])
  } catch (error) {
    requireDemoMode(error)
    return filterRows(localOrders, params, ['salesOrderNo', 'quoteNo', 'customerName'])
  }
}

export async function fetchSalesOrderDetail(id) {
  const local = localOrders.find(item => Number(item.id) === Number(id))
  try {
    const detail = await getSalesOrderDraft(id)
    return draftOverviewToSalesOrderDetail(detail)
  } catch (error) {
    requireDemoMode(error)
    return local || localOrders[0]
  }
}

export async function confirmSalesOrder(id) {
  try {
    return draftOverviewToSalesOrderDetail(await confirmSalesOrderDraft(id, { operatorName: 'sales' }))
  } catch (error) {
    requireDemoMode(error)
    const order = localOrders.find(item => Number(item.id) === Number(id))
    if (order) {
      order.orderStatus = 'confirmed'
      order.productionStatus = '待排产'
    }
    return order
  }
}

export async function pushSalesOrderToPlanning(id) {
  try {
    const result = await pushSalesOrderDraftToOrderPool(id, { operatorName: 'sales' })
    return {
      order: draftOverviewToSalesOrderDetail(result.draft),
      createdCount: result.createdCount || 0,
      message: result.message
    }
  } catch (error) {
    requireDemoMode(error)
    const order = localOrders.find(item => Number(item.id) === Number(id))
    if (order) {
      order.orderStatus = 'pushed_to_pool'
      order.productionStatus = '已入订单池'
    }
    return { order, createdCount: 1, message: '销售订单已进入订单池' }
  }
}

export async function cancelSalesOrder(id) {
  try {
    return draftOverviewToSalesOrderDetail(await cancelSalesOrderDraft(id, { operatorName: 'sales' }))
  } catch (error) {
    requireDemoMode(error)
    const order = localOrders.find(item => Number(item.id) === Number(id))
    if (order) {
      order.orderStatus = 'cancelled'
      order.productionStatus = '已取消'
    }
    return order
  }
}

export async function fetchDeliveryTrackings(params = {}) {
  const rows = localDeliveries.map(item => ({ ...item }))
  return filterRows(rows, params, ['deliveryNo', 'salesOrderNo', 'customerName', 'warehouse', 'trackingNo'])
}

function quoteToRfqInquiry(quote, overview = {}) {
  const source = overview.sourceDocuments?.[0] || overview.files?.find(item => item.filePurpose === 'rfq') || {}
  const lines = overview.lines || []
  const unmatchedCount = lines.filter(line => !line.productId || String(line.matchStatus || '').toLowerCase() === 'unmatched').length
  return {
    id: quote.id,
    rfqNo: quote.sourceRef || `RFQ-${quote.id}`,
    customerName: quote.customerName || '未关联客户',
    sourceName: source.originalName || quote.sourceType || quote.quoteTitle || '手工录入需求',
    sourceType: source.sourceType || quote.sourceType || 'RFQ',
    demandLineCount: lines.length || Number(quote.lineCount || 0),
    recognitionStatus: rfqStatusLabel(quote.quoteStatus, source.parseStatus),
    unmatchedCount,
    targetQuoteId: quote.id,
    targetQuoteNo: quote.quoteNo || `QT-${quote.id}`,
    quoteStatus: quoteStatusLabel(quote.quoteStatus),
    aiTaskNo: overview.reviewTasks?.[0]?.taskNo || quote.currentStep || '-',
    createdAt: quote.createdAt || quote.updatedAt
  }
}

function draftToSalesOrder(order) {
  return {
    ...order,
    quoteNo: order.quoteNo || (order.quoteId ? `QT#${order.quoteId}` : '-'),
    orderDate: dateOnly(order.createdAt),
    dueDate: order.dueDate || '-',
    itemSummary: order.itemSummary || '查看明细',
    productionStatus: productionStatus(order.orderStatus),
    deliveryStatus: order.deliveryStatus || '待发货',
    invoiceStatus: order.invoiceStatus || '未开票',
    paymentStatus: order.paymentStatus || '未收款'
  }
}

function draftOverviewToSalesOrderDetail(detail) {
  const order = draftToSalesOrder(detail.order || {})
  const lines = detail.lines || []
  return {
    ...order,
    dueDate: earliestDueDate(lines) || order.dueDate,
    itemSummary: summarizeLines(lines),
    lines,
    auditLogs: detail.auditLogs || [],
    planningOrders: detail.planningOrders || []
  }
}

function filterRows(rows, params, keywordFields) {
  const keyword = String(params.keyword || '').trim().toLowerCase()
  const status = String(params.status || '').trim()
  const quoteId = String(params.quoteId || '').trim()
  const signStatus = String(params.signStatus || '').trim()
  return rows.filter(row => {
    const keywordMatched = !keyword || keywordFields.some(field => String(row[field] || '').toLowerCase().includes(keyword))
    const statusMatched = !status || row.orderStatus === status || row.recognitionStatus === status || row.deliveryStatus === status
    const quoteMatched = !quoteId || String(row.quoteId || '') === quoteId
    const signMatched = !signStatus || row.signStatus === signStatus
    return keywordMatched && statusMatched && quoteMatched && signMatched
  })
}

function rfqStatusLabel(quoteStatus, parseStatus) {
  if (parseStatus === 'failed') return '识别异常'
  if (['demand_parsed', 'product_matched', 'priced', 'pending_approval', 'approved', 'sent', 'accepted'].includes(quoteStatus)) {
    return '已识别'
  }
  if (quoteStatus === 'draft') return '待识别'
  return parseStatus === 'parsed' ? '已识别' : '待复核'
}

function quoteStatusLabel(status) {
  const map = {
    draft: '草稿',
    demand_parsed: '已解析',
    product_matched: '已匹配',
    priced: '已计价',
    pending_approval: '待审批',
    approved: '已审批',
    sent: '已发送',
    accepted: '已接受',
    sales_order_draft: '已转销售订单'
  }
  return map[status] || status || '待生成'
}

function productionStatus(status) {
  const map = {
    draft: '待确认',
    confirmed: '待排产',
    pushed_to_pool: '已入订单池',
    cancelled: '已取消'
  }
  return map[status] || status || '待确认'
}

function summarizeLines(lines) {
  if (!lines?.length) return '暂无明细'
  const first = lines[0]
  const total = lines.reduce((sum, line) => sum + Number(line.quantity || 0), 0)
  return `${first.productName || first.productCode || '商品'}等 ${lines.length} 行 / ${total.toLocaleString('zh-CN')}`
}

function earliestDueDate(lines) {
  const dates = (lines || []).map(line => line.requiredDeliveryDate).filter(Boolean).sort()
  return dates[0] || ''
}

function dateOnly(value) {
  return value ? String(value).slice(0, 10) : today
}
