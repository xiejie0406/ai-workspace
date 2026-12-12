import Layout from '@/layout/index.vue'
import { defineAsyncComponent, defineComponent, h } from 'vue'
import BusinessPage from './BusinessPage.vue'
import {
  ChatDotRound,
  Collection,
  Calendar,
  DataAnalysis,
  DocumentChecked,
  Files,
  Goods,
  Money,
  Operation,
  Setting,
  Van,
  User
} from '@element-plus/icons-vue'

const ERP_MODULE_ROADMAP = () => import('@/views/knowflow/pages/ERPModuleRoadmap.vue')

const erpRoadmap = (options) => ({
  phase: 'Phase 0 菜单骨架',
  value: '先明确模块边界和业务对象，后续按 ERP 闭环逐步接入真实数据。',
  flow: '页面会围绕来源单据、业务明细、状态流转、关联记录和审计日志展开。',
  objects: ['业务单据', '业务对象', '状态流转', '审计日志'],
  steps: ['完成列表与筛选', '补齐详情与编辑', '接入后端接口', '加入权限和审计'],
  ...options
})

const sourceRoutes = [
  {
    path: '/knowflow/legacy-home',
    name: 'Home',
    component: () => import('@/views/knowflow/legacy/Home.vue'),
    meta: {
      title: '首页 - 鱼皮AI超级智能体应用平台',
      description: '鱼皮AI超级智能体应用平台提供AI恋爱大师和AI超级智能体服务，满足您的各种AI对话需求'
    }
  },
  {
    path: '/knowflow/love-master',
    name: 'LoveMaster',
    component: () => import('@/views/knowflow/legacy/LoveMaster.vue'),
    meta: {
      title: 'AI恋爱大师 - 鱼皮AI超级智能体应用平台',
      description: 'AI恋爱大师是鱼皮AI超级智能体应用平台的专业情感顾问，帮你解答各种恋爱问题，提供情感建议'
    }
  },
  {
    path: '/knowflow/super-agent',
    name: 'SuperAgent',
    component: () => import('@/views/knowflow/legacy/SuperAgent.vue'),
    meta: {
      title: 'AI超级智能体 - 鱼皮AI超级智能体应用平台',
      description: 'AI超级智能体是鱼皮AI超级智能体应用平台的全能助手，能解答各类专业问题，提供精准建议和解决方案'
    }
  },
  {
    path: '/knowflow/medical-consult',
    name: 'MedicalConsult',
    component: () => import('@/views/knowflow/legacy/MedicalConsult.vue'),
    meta: {
      title: '医疗咨询助手 - 鱼皮AI超级智能体',
      description: '基于RAG技术的专业医疗辅助决策工具'
    }
  },
  {
    path: '/knowflow',
    component: undefined,
    redirect: '/knowflow/erp/dashboard',
    meta: {
      title: 'KnowFlow Agent - 企业 AI 知识库工作台'
    },
    children: [
      {
        path: 'dashboard',
        name: 'KnowFlowDashboard',
        component: () => import('@/views/knowflow/pages/Dashboard.vue'),
        meta: {
          title: '工作台 - KnowFlow Agent',
          icon: DataAnalysis
        }
      },
      {
        path: 'kb',
        name: 'KnowFlowKnowledgeBases',
        component: () => import('@/views/knowflow/pages/KnowledgeBases.vue'),
        meta: {
          title: '知识库 - KnowFlow Agent',
          icon: Collection
        }
      },
      {
        path: 'kb/:id',
        name: 'KnowFlowKnowledgeBaseDetail',
        component: () => import('@/views/knowflow/pages/KnowledgeBaseDetail.vue'),
        meta: {
          title: '文档管理 - KnowFlow Agent',
          icon: Collection
        }
      },
      {
        path: 'chat',
        name: 'KnowFlowChat',
        component: () => import('@/views/knowflow/pages/KnowledgeChat.vue'),
        meta: {
          title: 'AI 问答 - KnowFlow Agent',
          icon: ChatDotRound
        }
      },
      {
        path: 'erp',
        redirect: '/knowflow/erp/dashboard'
      },
      {
        path: 'erp/dashboard',
        name: 'ErpDashboard',
        component: () => import('@/views/knowflow/pages/ErpDashboard.vue'),
        meta: {
          title: 'ERP 工作台 - KnowFlow ERP',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/customers',
        name: 'ErpCustomers',
        component: () => import('@/views/knowflow/pages/CustomerMasterData.vue'),
        meta: {
          title: '客户资料 - KnowFlow ERP',
          icon: User,
          placeholder: {
            title: '客户资料',
            description: '维护客户主体、联系人、结算条件和历史报价档案，作为报价单和销售订单的业务前置。',
            action: '新增客户',
            note: '客户资料页后续会承接报价单主线，确保每张正式报价都能追溯客户主体。',
            todos: ['客户列表', '联系人管理', '报价档案', '客户状态与审计']
          }
        }
      },
      {
        path: 'erp/suppliers',
        name: 'ErpSuppliers',
        component: () => import('@/views/knowflow/pages/SupplierMasterData.vue'),
        meta: {
          title: '供应商资料 - KnowFlow ERP',
          icon: User
        }
      },
      {
        path: 'erp/products',
        name: 'ErpProducts',
        component: () => import('@/views/knowflow/pages/ProductMasterData.vue'),
        meta: {
          title: '商品资料 - KnowFlow ERP',
          icon: Goods
        }
      },
      {
        path: 'erp/product-governance',
        name: 'ErpProductGovernance',
        component: () => import('@/views/knowflow/pages/ProductGovernance.vue'),
        meta: {
          title: '商品治理 - KnowFlow Agent',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/manufacturing-data',
        name: 'ErpManufacturingData',
        component: () => import('@/views/knowflow/pages/ManufacturingMasterData.vue'),
        meta: {
          title: '生产资料 - KnowFlow ERP',
          icon: Operation
        }
      },
      {
        path: 'erp/warehouse-locations',
        name: 'ErpWarehouseLocations',
        component: () => import('@/views/knowflow/pages/WarehouseLocations.vue'),
        meta: {
          title: '仓库与库位 - KnowFlow ERP',
          icon: Van
        }
      },
      {
        path: 'erp/rfq-inquiries',
        name: 'ErpRfqInquiries',
        component: () => import('@/views/knowflow/pages/RfqInquiries.vue'),
        meta: {
          title: 'RFQ 询价 - KnowFlow ERP',
          icon: Files
        }
      },
      {
        path: 'erp/quotes',
        name: 'ErpQuotes',
        component: () => import('@/views/knowflow/pages/QuoteList.vue'),
        meta: {
          title: '报价单 - KnowFlow ERP',
          icon: Money
        }
      },
      {
        path: 'erp/sales-orders',
        name: 'ErpSalesOrders',
        component: () => import('@/views/knowflow/pages/SalesOrders.vue'),
        meta: {
          title: '销售订单 - KnowFlow ERP',
          icon: DocumentChecked
        }
      },
      {
        path: 'erp/sales-order-drafts',
        redirect: to => ({
          path: '/knowflow/erp/sales-orders',
          query: to.query
        })
      },
      {
        path: 'erp/delivery-tracking',
        name: 'ErpDeliveryTracking',
        component: () => import('@/views/knowflow/pages/DeliveryTracking.vue'),
        meta: {
          title: '发货跟踪 - KnowFlow ERP',
          icon: Van
        }
      },
      {
        path: 'erp/purchase-requests',
        name: 'ErpPurchaseRequests',
        component: () => import('@/views/knowflow/pages/PurchaseRequests.vue'),
        meta: {
          title: '采购需求 - KnowFlow ERP',
          icon: DocumentChecked
        }
      },
      {
        path: 'erp/purchase-orders',
        name: 'ErpPurchaseOrders',
        component: () => import('@/views/knowflow/pages/PurchaseOrders.vue'),
        meta: {
          title: '采购订单 - KnowFlow ERP',
          icon: Money
        }
      },
      {
        path: 'erp/purchase-receipts',
        name: 'ErpPurchaseReceipts',
        component: () => import('@/views/knowflow/pages/PurchaseReceipts.vue'),
        meta: {
          title: '到货入库 - KnowFlow ERP',
          icon: Van
        }
      },
      {
        path: 'erp/supplier-prices',
        name: 'ErpSupplierPrices',
        component: () => import('@/views/knowflow/pages/SupplierPrices.vue'),
        meta: {
          title: '供应商价格 - KnowFlow ERP',
          icon: Money
        }
      },
      {
        path: 'erp/purchase-reconciliation',
        name: 'ErpPurchaseReconciliation',
        component: () => import('@/views/knowflow/pages/PurchaseReconciliation.vue'),
        meta: {
          title: '采购对账 - KnowFlow ERP',
          icon: Files
        }
      },
      {
        path: 'erp/planning',
        name: 'ErpPlanning',
        component: () => import('@/views/knowflow/pages/ErpPlanning.vue'),
        meta: {
          title: '订单池 - KnowFlow ERP',
          icon: Calendar
        }
      },
      {
        path: 'erp/material-readiness',
        name: 'ErpMaterialReadiness',
        component: () => import('@/views/knowflow/pages/MaterialReadiness.vue'),
        meta: {
          title: '齐套检查 - KnowFlow ERP',
          icon: Operation
        }
      },
      {
        path: 'erp/production-orders',
        name: 'ErpProductionOrders',
        component: () => import('@/views/knowflow/pages/ProductionOrders.vue'),
        meta: {
          title: '生产订单 - KnowFlow ERP',
          icon: Calendar,
          roadmap: erpRoadmap({
            description: '管理来源销售订单、成品商品、BOM 版本、工艺路线和计划进度。',
            value: '把可生产需求转成可执行、可追踪的制造任务。',
            flow: '订单池 -> 齐套检查 -> 生产订单 -> 工单 -> 报工 -> 完工入库。',
            phase: 'Phase 3 生产执行补齐',
            objects: ['生产订单号', '来源销售订单', '成品商品', '计划数量', 'BOM 版本', '状态']
          })
        }
      },
      {
        path: 'erp/work-orders',
        name: 'ErpWorkOrders',
        component: () => import('@/views/knowflow/pages/WorkOrders.vue'),
        meta: {
          title: '工单管理 - KnowFlow ERP',
          icon: Operation,
          roadmap: erpRoadmap({
            description: '按工艺路线拆解生产订单，跟踪工序、设备、数量和状态。',
            value: '把生产计划落到工序和资源，支撑报工、质检和进度追踪。',
            flow: '生产订单 -> 工单 -> 工序报工 -> 过程检验 -> 完工入库。',
            phase: 'Phase 3 生产执行补齐',
            objects: ['工单号', '生产订单', '工序', '设备', '计划数量', '已报工数量']
          })
        }
      },
      {
        path: 'erp/operation-reports',
        name: 'ErpOperationReports',
        component: () => import('@/views/knowflow/pages/OperationReports.vue'),
        meta: {
          title: '工序报工 - KnowFlow ERP',
          icon: DocumentChecked,
          roadmap: erpRoadmap({
            description: '记录工单操作人、良品、不良、工时、设备和异常原因。',
            value: '让生产现场数据回流到订单进度、质量和成本核算。',
            flow: '工单 -> 报工单 -> 过程检验 -> 生产进度 -> 成本归集。',
            phase: 'Phase 3 生产执行补齐',
            objects: ['报工单号', '工单', '操作人', '良品数量', '不良数量', '质检状态']
          })
        }
      },
      {
        path: 'erp/finished-goods-receipt',
        name: 'ErpFinishedGoodsReceipt',
        component: () => import('@/views/knowflow/pages/FinishedGoodsReceipt.vue'),
        meta: {
          title: '完工入库 - KnowFlow ERP',
          icon: Van,
          roadmap: erpRoadmap({
            description: '管理生产完工批次、入库仓库、质检结果和入库状态。',
            value: '把制造产出正式转成库存，并保留批次、质量和工单来源。',
            flow: '工序报工 -> 成品检验 -> 完工入库 -> 库存台账 -> 库存流水。',
            phase: 'Phase 3 生产执行补齐',
            objects: ['完工入库单号', '生产订单', '商品', '批次', '完工数量', '入库状态']
          })
        }
      },
      {
        path: 'erp/warehouse',
        name: 'ErpWarehouse',
        component: () => import('@/views/knowflow/pages/ErpWarehouseAssistant.vue'),
        meta: {
          title: '库存台账 - KnowFlow ERP',
          icon: Van
        }
      },
      {
        path: 'erp/available-quantity',
        name: 'ErpAvailableQuantity',
        component: () => import('@/views/knowflow/pages/AvailableQuantity.vue'),
        meta: {
          title: '可用量查询 - KnowFlow ERP',
          icon: DataAnalysis,
          roadmap: erpRoadmap({
            description: '解释现有量、预留量、冻结量、待入库、待出库和可用量。',
            value: '让销售、采购和生产都能看到库存是否真正可用，以及可用量的来源。',
            flow: '库存台账 + 销售预留 + 质量冻结 + 采购待入库 + 出库计划 -> 可用量。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['商品', '仓库', '现有量', '预留量', '冻结量', '可用量']
          })
        }
      },
      {
        path: 'erp/inventory-transactions',
        name: 'ErpInventoryTransactions',
        component: () => import('@/views/knowflow/pages/InventoryTransactions.vue'),
        meta: {
          title: '库存流水 - KnowFlow ERP',
          icon: Files
        }
      },
      {
        path: 'erp/inbound-orders',
        name: 'ErpInboundOrders',
        component: () => import('@/views/knowflow/pages/InboundOrders.vue'),
        meta: {
          title: '入库单 - KnowFlow ERP',
          icon: Van,
          roadmap: erpRoadmap({
            description: '管理采购入库、生产完工入库和其他入库业务。',
            value: '让库存增加来自明确单据，保证数量变化可追踪。',
            flow: '来源业务 -> 入库单 -> 审批确认 -> 库存流水 -> 库存台账。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['入库单号', '来源业务', '商品明细', '仓库库位', '批次', '状态']
          })
        }
      },
      {
        path: 'erp/outbound-orders',
        name: 'ErpOutboundOrders',
        component: () => import('@/views/knowflow/pages/OutboundOrders.vue'),
        meta: {
          title: '出库单 - KnowFlow ERP',
          icon: Van,
          roadmap: erpRoadmap({
            description: '管理销售出库、生产领料和其他出库业务。',
            value: '让库存减少来自明确单据，并同步销售、生产和财务来源。',
            flow: '销售发货或生产领料 -> 出库单 -> 审批确认 -> 库存流水。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['出库单号', '来源业务', '商品明细', '仓库库位', '批次', '状态']
          })
        }
      },
      {
        path: 'erp/transfer-orders',
        name: 'ErpTransferOrders',
        component: () => import('@/views/knowflow/pages/TransferOrders.vue'),
        meta: {
          title: '调拨单 - KnowFlow ERP',
          icon: Operation,
          roadmap: erpRoadmap({
            description: '管理仓库、库区、库位之间的库存转出和转入。',
            value: '让跨仓、跨库位移动有来源、有状态、有审计。',
            flow: '调拨申请 -> 转出确认 -> 转入确认 -> 库存流水。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['调拨单号', '转出仓库', '转入仓库', '商品明细', '批次', '状态']
          })
        }
      },
      {
        path: 'erp/inventory-counts',
        name: 'ErpInventoryCounts',
        component: () => import('@/views/knowflow/pages/InventoryCounts.vue'),
        meta: {
          title: '盘点单 - KnowFlow ERP',
          icon: DocumentChecked,
          roadmap: erpRoadmap({
            description: '管理盘点范围、账面数量、实盘数量和差异处理。',
            value: '把库存差异变成可复核、可审批、可生成调整单的业务过程。',
            flow: '盘点计划 -> 实盘录入 -> 差异确认 -> 库存调整 -> 审计记录。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['盘点单号', '盘点范围', '账面数量', '实盘数量', '差异数量', '状态']
          })
        }
      },
      {
        path: 'erp/inventory-adjustments',
        name: 'ErpInventoryAdjustments',
        component: () => import('@/views/knowflow/pages/InventoryAdjustments.vue'),
        meta: {
          title: '库存调整 - KnowFlow ERP',
          icon: Operation,
          roadmap: erpRoadmap({
            description: '管理盘点差异、质量冻结解除和其他库存调整申请。',
            value: '库存调整必须经过单据、审批和审计，避免直接裸改库存数量。',
            flow: '调整申请 -> 审批 -> 生效 -> 库存流水 -> 审计日志。',
            phase: 'Phase 2 库存单据补齐',
            objects: ['调整单号', '调整原因', '商品明细', '调整数量', '审批状态', '审计日志']
          })
        }
      },
      {
        path: 'erp/quality/incoming-inspection',
        name: 'ErpIncomingInspection',
        component: () => import('@/views/knowflow/pages/IncomingInspection.vue'),
        meta: {
          title: '来料检验 - KnowFlow ERP',
          icon: DocumentChecked
        }
      },
      {
        path: 'erp/quality/process-inspection',
        name: 'ErpProcessInspection',
        component: () => import('@/views/knowflow/pages/ProcessInspection.vue'),
        meta: {
          title: '过程检验 - KnowFlow ERP',
          icon: Operation
        }
      },
      {
        path: 'erp/quality/finished-inspection',
        name: 'ErpFinishedInspection',
        component: () => import('@/views/knowflow/pages/FinishedInspection.vue'),
        meta: {
          title: '成品检验 - KnowFlow ERP',
          icon: DocumentChecked
        }
      },
      {
        path: 'erp/quality/exceptions',
        name: 'ErpQualityExceptions',
        component: () => import('@/views/knowflow/pages/QualityExceptions.vue'),
        meta: {
          title: '异常处理 - KnowFlow ERP',
          icon: Files
        }
      },
      {
        path: 'erp/quality/lot-traceability',
        name: 'ErpLotTraceability',
        component: () => import('@/views/knowflow/pages/LotTraceability.vue'),
        meta: {
          title: '批次追溯 - KnowFlow ERP',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/finance',
        name: 'ErpFinance',
        component: () => import('@/views/knowflow/pages/ErpFinance.vue'),
        meta: {
          title: '财务管理 - KnowFlow ERP',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/finance/receivables',
        name: 'ErpReceivables',
        component: () => import('@/views/knowflow/pages/Receivables.vue'),
        meta: {
          title: '应收账款 - KnowFlow ERP',
          icon: Money
        }
      },
      {
        path: 'erp/finance/payables',
        name: 'ErpPayables',
        component: () => import('@/views/knowflow/pages/Payables.vue'),
        meta: {
          title: '应付账款 - KnowFlow ERP',
          icon: Money
        }
      },
      {
        path: 'erp/finance/cashflows',
        name: 'ErpCashflows',
        component: () => import('@/views/knowflow/pages/Cashflows.vue'),
        meta: {
          title: '收付款流水 - KnowFlow ERP',
          icon: Files
        }
      },
      {
        path: 'erp/finance/reconciliations',
        name: 'ErpReconciliations',
        component: () => import('@/views/knowflow/pages/Reconciliations.vue'),
        meta: {
          title: '核销管理 - KnowFlow ERP',
          icon: Operation
        }
      },
      {
        path: 'erp/finance/invoices',
        name: 'ErpInvoices',
        component: () => import('@/views/knowflow/pages/Invoices.vue'),
        meta: {
          title: '发票管理 - KnowFlow ERP',
          icon: DocumentChecked
        }
      },
      {
        path: 'erp/finance/cost-margin',
        name: 'ErpCostMargin',
        component: () => import('@/views/knowflow/pages/CostMargin.vue'),
        meta: {
          title: '成本与毛利 - KnowFlow ERP',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/ai-tasks',
        redirect: '/knowflow/erp/ai-tasks/all'
      },
      {
        path: 'erp/ai-tasks/all',
        name: 'ErpAllAiTasks',
        component: () => import('@/views/knowflow/pages/AiTaskCenter.vue'),
        meta: {
          title: 'AI 任务中心 - KnowFlow ERP',
          icon: Files,
          taskTab: 'all'
        }
      },
      {
        path: 'erp/ai-tasks/product-imports',
        name: 'ErpProductImportTasks',
        component: () => import('@/views/knowflow/pages/AiTaskCenter.vue'),
        meta: {
          title: '商品导入任务 - KnowFlow ERP',
          icon: Goods,
          taskTab: 'product_import'
        }
      },
      {
        path: 'erp/ai-tasks/rfq',
        name: 'ErpRfqTasks',
        component: () => import('@/views/knowflow/pages/AiTaskCenter.vue'),
        meta: {
          title: 'RFQ 识别任务 - KnowFlow ERP',
          icon: Money,
          taskTab: 'rfq_parse'
        }
      },
      {
        path: 'erp/ai-tasks/planning',
        name: 'ErpPlanningSuggestionTasks',
        component: ERP_MODULE_ROADMAP,
        meta: {
          title: '排产建议任务 - KnowFlow ERP',
          icon: Calendar,
          roadmap: erpRoadmap({
            description: '管理 AI 排产建议任务、来源订单、建议结果和人工采纳状态。',
            value: '让 AI 排产建议成为可追踪的任务，而不是直接越权改生产计划。',
            flow: '订单池 -> AI 排产建议 -> 人工确认 -> 生产计划或生产订单。',
            phase: 'Phase 4 AI 增强补齐',
            objects: ['任务号', '来源业务', '建议结果', '成功数', '失败数', '采纳状态']
          })
        }
      },
      {
        path: 'erp/ai-tasks/inventory-exceptions',
        name: 'ErpInventoryExceptionTasks',
        component: ERP_MODULE_ROADMAP,
        meta: {
          title: '库存异常任务 - KnowFlow ERP',
          icon: Van,
          roadmap: erpRoadmap({
            description: '管理 AI 对缺料、呆滞、冻结、异常波动等库存问题的诊断任务。',
            value: '让库存异常先形成建议和审计，再由人工触发采购、调整或盘点。',
            flow: '库存监控 -> AI 异常诊断 -> 处理建议 -> 人工确认 -> 业务单据。',
            phase: 'Phase 4 AI 增强补齐',
            objects: ['任务号', '异常类型', '来源库存', '建议动作', '处理状态', '审计日志']
          })
        }
      },
      {
        path: 'erp/ai-tasks/failures',
        name: 'ErpFailedAiTasks',
        component: () => import('@/views/knowflow/pages/AiTaskCenter.vue'),
        meta: {
          title: '失败任务 - KnowFlow ERP',
          icon: Files,
          taskTab: 'failed'
        }
      },
      {
        path: 'erp/ai-tasks/audit',
        name: 'ErpAiAuditLogs',
        component: () => import('@/views/knowflow/pages/AiTaskCenter.vue'),
        meta: {
          title: 'AI 审计日志 - KnowFlow ERP',
          icon: Files,
          taskTab: 'audit'
        }
      },
      {
        path: 'erp/reports',
        redirect: '/knowflow/erp/reports/business-dashboard'
      },
      {
        path: 'erp/reports/business-dashboard',
        name: 'ErpBusinessDashboard',
        component: () => import('@/views/knowflow/pages/BusinessDashboard.vue'),
        meta: {
          title: '经营看板 - KnowFlow ERP',
          icon: DataAnalysis
        }
      },
      {
        path: 'erp/reports/sales',
        name: 'ErpSalesReports',
        component: () => import('@/views/knowflow/pages/SalesReports.vue'),
        meta: {
          title: '销售报表 - KnowFlow ERP',
          icon: DataAnalysis,
          roadmap: erpRoadmap({
            description: '分析客户销售排行、商品销售排行、报价转化率和交付准时率。',
            value: '把销售过程和履约结果汇总成经营复盘视图。',
            flow: 'RFQ -> 报价 -> 销售订单 -> 发货 -> 销售分析。',
            phase: 'Phase 4 报表分析补齐',
            objects: ['客户排行', '商品排行', '报价转化率', '订单准时率']
          })
        }
      },
      {
        path: 'erp/reports/inventory',
        name: 'ErpInventoryReports',
        component: () => import('@/views/knowflow/pages/InventoryReports.vue'),
        meta: {
          title: '库存报表 - KnowFlow ERP',
          icon: DataAnalysis,
          roadmap: erpRoadmap({
            description: '分析库存金额、呆滞库存、周转天数、缺料清单和库存差异。',
            value: '让库存不只停留在台账，而能支持采购、销售和生产决策。',
            flow: '库存台账 -> 库存流水 -> 库存单据 -> 库存分析。',
            phase: 'Phase 4 报表分析补齐',
            objects: ['库存金额', '呆滞库存', '周转天数', '缺料清单', '库存差异']
          })
        }
      },
      {
        path: 'erp/reports/production',
        name: 'ErpProductionReports',
        component: () => import('@/views/knowflow/pages/ProductionReports.vue'),
        meta: {
          title: '生产报表 - KnowFlow ERP',
          icon: DataAnalysis,
          roadmap: erpRoadmap({
            description: '分析生产达成率、工单延期、设备负荷和不良率。',
            value: '把生产计划、工单、报工和质检数据汇总为制造效率视图。',
            flow: '生产订单 -> 工单 -> 报工 -> 质量检验 -> 生产分析。',
            phase: 'Phase 4 报表分析补齐',
            objects: ['生产达成率', '工单延期', '设备负荷', '不良率']
          })
        }
      },
      {
        path: 'erp/reports/finance',
        name: 'ErpFinanceReports',
        component: () => import('@/views/knowflow/pages/FinanceReports.vue'),
        meta: {
          title: '财务报表 - KnowFlow ERP',
          icon: DataAnalysis,
          roadmap: erpRoadmap({
            description: '分析应收账龄、应付账龄、收付款趋势和毛利变化。',
            value: '让销售、采购、库存和生产最终回到经营结果。',
            flow: '应收应付 -> 收付款 -> 核销 -> 成本毛利 -> 财务分析。',
            phase: 'Phase 4 报表分析补齐',
            objects: ['应收账龄', '应付账龄', '收付款趋势', '毛利分析']
          })
        }
      },
      {
        path: 'erp/settings/dictionaries',
        name: 'ErpDictionaries',
        component: () => import('@/views/knowflow/pages/ErpDictionaries.vue'),
        meta: {
          title: '基础字典 - KnowFlow ERP',
          icon: Setting
        }
      },
      {
        path: 'erp/settings/users',
        name: 'ErpUsersPermissions',
        component: () => import('@/views/knowflow/pages/UsersPermissions.vue'),
        meta: {
          title: '用户权限 - KnowFlow ERP',
          icon: User
        }
      },
      {
        path: 'erp/settings/approval-rules',
        name: 'ErpApprovalRules',
        component: () => import('@/views/knowflow/pages/ErpApprovalRules.vue'),
        meta: {
          title: '审批规则 - KnowFlow ERP',
          icon: Operation
        }
      },
      {
        path: 'erp/settings/coding-rules',
        name: 'ErpCodingRules',
        component: () => import('@/views/knowflow/pages/CodingRules.vue'),
        meta: {
          title: '编码规则 - KnowFlow ERP',
          icon: Setting,
          roadmap: erpRoadmap({
            description: '维护不同单据类型的编码前缀、日期格式、流水位数和当前流水号。',
            value: '让业务单据编号统一、可读、可审计，并避免人工重复编码。',
            flow: '单据类型 -> 编码规则 -> 新建单据自动取号 -> 审计记录。',
            phase: 'Phase 4 系统配置补齐',
            objects: ['单据类型', '编码前缀', '日期格式', '流水位数', '当前流水号', '状态']
          })
        }
      },
      {
        path: 'erp/settings/import-templates',
        name: 'ErpImportTemplates',
        component: () => import('@/views/knowflow/pages/ImportTemplates.vue'),
        meta: {
          title: '数据导入模板 - KnowFlow ERP',
          icon: Files,
          roadmap: erpRoadmap({
            description: '维护不同模块的数据导入模板、必填字段、示例文件和最近导入任务。',
            value: '让商品、客户、供应商、库存等批量导入更稳定、更可追踪。',
            flow: '模板配置 -> 文件导入 -> AI 校验建议 -> 导入任务 -> 业务记录。',
            phase: 'Phase 4 系统配置补齐',
            objects: ['模板类型', '适用模块', '必填字段', '示例文件', '最近导入任务', '启用状态']
          })
        }
      },
      {
        path: 'erp/settings/system',
        name: 'ErpSystemSettings',
        component: () => import('@/views/knowflow/pages/Settings.vue'),
        meta: {
          title: '系统设置 - KnowFlow ERP',
          icon: Setting
        }
      },
      {
        path: 'erp-ai',
        redirect: '/knowflow/erp-ai/item'
      },
      {
        path: 'erp-ai/warehouse',
        name: 'ErpAiWarehouseAssistant',
        component: () => import('@/views/knowflow/pages/ErpAiAssistant.vue'),
        meta: {
          title: 'AI 仓库助手 - KnowFlow Agent',
          icon: Van
        }
      },
      {
        path: 'erp-ai/:assistant',
        name: 'ErpAiAssistant',
        component: () => import('@/views/knowflow/pages/ErpAiAssistant.vue'),
        meta: {
          title: 'ERP AI 助手 - KnowFlow Agent',
          icon: Operation
        }
      },
      {
        path: 'sop',
        name: 'SopAssistant',
        component: () => import('@/views/knowflow/pages/SopAssistant.vue'),
        meta: {
          title: 'SOP 助手 - KnowFlow Agent',
          icon: Operation
        }
      },
      {
        path: 'reports',
        name: 'Reports',
        component: () => import('@/views/knowflow/pages/Reports.vue'),
        meta: {
          title: '报告中心 - KnowFlow Agent',
          icon: DocumentChecked
        }
      },
      {
        path: 'admin/logs',
        name: 'QaLogs',
        component: () => import('@/views/knowflow/pages/QaLogs.vue'),
        meta: {
          title: '问答日志 - KnowFlow Agent',
          icon: Files
        }
      },
      {
        path: 'admin/users',
        name: 'UsersPermissions',
        component: () => import('@/views/knowflow/pages/UsersPermissions.vue'),
        meta: {
          title: '用户与权限 - KnowFlow Agent',
          icon: User
        }
      },
      {
        path: 'admin/settings',
        name: 'Settings',
        component: () => import('@/views/knowflow/pages/Settings.vue'),
        meta: {
          title: '系统设置 - KnowFlow Agent',
          icon: Setting
        }
      }
    ]
  }
]


const wrapPage = loader => defineComponent({
  setup() {
    const page = defineAsyncComponent(loader)
    return () => h(BusinessPage, null, { default: () => h(page) })
  }
})
sourceRoutes.push({path:'/knowflow/sales-order-drafts-legacy', name:'KnowFlowSalesOrderDraftsLegacy', component:()=>import('./pages/SalesOrderDrafts.vue'), meta:{title:'原销售订单草稿页'}})
sourceRoutes.push({path:'/knowflow/placeholder-legacy', name:'KnowFlowPlaceholderLegacy', component:()=>import('./pages/PlaceholderPage.vue'), meta:{title:'原业务占位组件'}})
sourceRoutes.push({path:'/knowflow/resources', name:'KnowFlowResources', component:()=>import('./Resources.vue'), meta:{title:'原项目资源'}})
const children = sourceRoutes.flatMap(route => route.children
  ? route.children.map(child => ({ ...child, path: `/knowflow/${child.path}` }))
  : [route]).map(route => ({
    ...route,
    ...(route.component ? { component: wrapPage(route.component) } : {}),
    ...(route.name ? { name: `Knowflow${route.name}` } : {}),
    meta: { ...route.meta, knowflowSourceName: route.name, activeMenu: '/knowflow/index', noCache: true }
  }))
export const knowflowPageLinks = children.filter(route => route.component && !route.path.includes(':')).map(route => ({
  path: route.path, title: String(route.meta?.title || '').split(' - ')[0]
}))
export const knowflowBusinessRoutes = [{
  path: '/knowflow-pages', component: Layout, hidden: true, permissions: ['knowflow:access'], children
}]
export default knowflowBusinessRoutes
