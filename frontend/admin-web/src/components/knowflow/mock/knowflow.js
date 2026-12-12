export const dashboardStats = [
  { label: '知识库', value: '12', change: '+2 本月新增', trend: 'up' },
  { label: '文档总数', value: '1,284', change: '+48 本周', trend: 'up' },
  { label: '今日提问', value: '356', change: '较昨日 +12%', trend: 'up' },
  { label: '命中率', value: '87.5%', change: '较上周 +3.2%', trend: 'up' },
  { label: '低评分', value: '18', change: '待处理', trend: 'warn' }
]

export const knowledgeBases = [
  {
    id: 'product',
    name: '产品手册库',
    icon: '📘',
    category: '售前支持',
    description: '产品功能、操作说明、版本变更和常见配置问题。',
    documents: 128,
    chunks: 4892,
    hitRate: 91,
    updatedAt: '10 分钟前',
    status: 'normal'
  },
  {
    id: 'service-sop',
    name: '售后 SOP 库',
    icon: '📗',
    category: '售后服务',
    description: '退费、维修、客户投诉、异常升级等标准流程。',
    documents: 45,
    chunks: 1203,
    hitRate: 84,
    updatedAt: '2 小时前',
    status: 'warning'
  },
  {
    id: 'hr',
    name: 'HR 制度库',
    icon: '📕',
    category: '人事制度',
    description: '入离职、请假、报销、绩效和员工手册。',
    documents: 67,
    chunks: 2456,
    hitRate: 76,
    updatedAt: '昨天',
    status: 'danger'
  },
  {
    id: 'maintenance',
    name: '设备维修库',
    icon: '📙',
    category: '制造运维',
    description: '设备手册、报警码、巡检记录和维修流程。',
    documents: 23,
    chunks: 890,
    hitRate: 93,
    updatedAt: '3 天前',
    status: 'normal'
  },
  {
    id: 'finance',
    name: '财务制度库',
    icon: '📒',
    category: '财务',
    description: '费用报销、付款审批、发票和预算制度。',
    documents: 12,
    chunks: 345,
    hitRate: null,
    updatedAt: '刚刚',
    status: 'new'
  }
]

export const documents = [
  {
    id: 1,
    name: '产品功能手册.pdf',
    type: 'PDF',
    size: '8.2MB',
    uploader: '张三',
    status: 'ready',
    progress: 100,
    chunks: 368,
    updatedAt: '今天 14:20',
    error: ''
  },
  {
    id: 2,
    name: '售后处理流程.docx',
    type: 'Word',
    size: '2.1MB',
    uploader: '李四',
    status: 'indexing',
    progress: 72,
    chunks: 0,
    updatedAt: '今天 13:48',
    error: ''
  },
  {
    id: 3,
    name: '常见问题.md',
    type: 'Markdown',
    size: '620KB',
    uploader: '王五',
    status: 'ready',
    progress: 100,
    chunks: 94,
    updatedAt: '昨天 18:12',
    error: ''
  },
  {
    id: 4,
    name: '官网帮助中心',
    type: 'URL',
    size: '-',
    uploader: '张三',
    status: 'failed',
    progress: 0,
    chunks: 0,
    updatedAt: '昨天 16:03',
    error: '网页正文抓取失败，疑似需要登录或存在反爬限制。'
  },
  {
    id: 5,
    name: '退费制度.pdf',
    type: 'PDF',
    size: '1.4MB',
    uploader: '赵六',
    status: 'queued',
    progress: 0,
    chunks: 0,
    updatedAt: '刚刚',
    error: ''
  }
]

export const chunks = [
  {
    id: '001',
    title: '产品概述',
    page: 1,
    content: 'KnowFlow Agent 是面向中小企业的私有化 AI 知识库平台，支持企业文档上传、智能问答、引用追溯和报告生成。'
  },
  {
    id: '002',
    title: '登录与权限',
    page: 2,
    content: '系统提供超级管理员、知识库管理员、业务主管和普通员工四类角色。不同角色可访问不同知识库和管理功能。'
  },
  {
    id: '003',
    title: '文档解析流程',
    page: 4,
    content: '文档上传后会依次进入排队中、解析中、分块中、索引中和已就绪状态。失败时支持查看原因并重试。'
  },
  {
    id: '004',
    title: '报告导出',
    page: 8,
    content: '系统支持将问答会话、客户问题汇总和 SOP 执行清单导出为 PDF，用于复盘、培训和管理汇报。'
  }
]

export const chatSessions = [
  { id: 'refund', title: '退费流程', time: '10:32' },
  { id: 'alarm', title: 'E03 报警', time: '09:48' },
  { id: 'contract', title: '合同审批', time: '昨天' },
  { id: 'onboard', title: '新员工入职', time: '周一' }
]

export const citations = [
  {
    id: 1,
    document: '售后处理流程.docx',
    location: '第 3 页 / 退费审批',
    confidence: '高',
    snippet: '客户提交退费申请后，客服需先核实订单状态和服务交付情况。符合条件的退费申请应提交主管审批。'
  },
  {
    id: 2,
    document: '退费制度.pdf',
    location: '第 8 页 / 时效要求',
    confidence: '中',
    snippet: '普通退费工单应在 2 个工作日内完成初审；涉及合同争议时需升级给法务或业务负责人。'
  }
]

export const initialMessages = [
  {
    id: 1,
    role: 'user',
    content: '客户申请退费怎么处理？',
    time: '10:32'
  },
  {
    id: 2,
    role: 'assistant',
    content: '根据售后 SOP，退费流程建议按以下步骤处理：\n\n1. 核实订单状态、付款记录和服务交付情况。\n2. 判断是否符合退费条件，包括退费期限、服务状态和合同约定。\n3. 符合条件时提交主管审批；涉及争议时升级给业务负责人。\n4. 审批通过后同步财务处理，并在工单中记录处理结果。\n\n如果客户情绪较强，建议先使用标准安抚话术，并承诺在 2 个工作日内反馈初审结果。',
    citations: [1, 2],
    time: '10:33'
  }
]

export const recentQuestions = [
  { question: '报销流程怎么走？', count: 56 },
  { question: '年假多少天？', count: 43 },
  { question: '试用期工资怎么算？', count: 38 },
  { question: '电脑故障报修流程？', count: 31 },
  { question: '出差申请怎么提交？', count: 27 }
]

export const missedQuestions = [
  { question: '离职交接需要哪些签字？', suggestion: '建议上传离职管理制度' },
  { question: '客户退货处理时效？', suggestion: '建议上传售后服务规范' },
  { question: '加班餐补标准是多少？', suggestion: '建议上传差旅报销制度' }
]

export const riskQueue = [
  {
    id: 'hr-low-hit',
    level: '高',
    title: 'HR 制度库命中率偏低',
    description: '近 7 天 24 个问题未命中，集中在离职交接和试用期制度。',
    action: '处理',
    target: '/knowflow/admin/logs?quality=missed'
  },
  {
    id: 'service-low-score',
    level: '中',
    title: '售后 SOP 库低评分增加',
    description: '退货、换新和超期售后流程存在 12 条差评。',
    action: '查看',
    target: '/knowflow/admin/logs?quality=bad'
  },
  {
    id: 'crawl-failed',
    level: '中',
    title: '官网帮助中心抓取失败',
    description: '3 个网页入库任务失败，疑似需要登录或存在反爬限制。',
    action: '重试',
    target: '/knowflow/kb/product'
  },
  {
    id: 'finance-new',
    level: '低',
    title: '财务制度库待初始化',
    description: '12 篇文档已上传，等待建立索引和抽样质检。',
    action: '继续',
    target: '/knowflow/kb/finance'
  }
]

export const ingestionSteps = [
  { name: '文件上传', description: '校验大小、格式和重复文件', status: 'done', progress: 100 },
  { name: '文本解析', description: '提取标题、表格、章节层级和页码', status: 'done', progress: 100 },
  { name: '智能切片', description: '按章节和 token 长度生成可检索分段', status: 'done', progress: 100 },
  { name: '向量化索引', description: '写入 PgVector 并建立引用关系', status: 'running', progress: 68 },
  { name: '抽样质检', description: '生成测试问题，验证召回和引用', status: 'waiting', progress: 0 }
]

export const qualityTasks = [
  {
    id: 'task-001',
    title: '补充离职交接制度',
    source: '离职交接需要哪些签字？',
    owner: 'HR 管理员',
    priority: '高',
    status: '待处理'
  },
  {
    id: 'task-002',
    title: '复核超期退货引用',
    source: '客户退货处理时效多久？',
    owner: '客服主管',
    priority: '中',
    status: '已分派'
  }
]

export const sopTemplates = [
  {
    id: 'refund',
    name: '客户退费处理',
    scene: '售后服务',
    owner: '客服主管',
    trigger: '客户提出退款、合同取消或服务终止申请',
    status: 'ready',
    usage: 128,
    updatedAt: '今天 11:20',
    steps: [
      '核实订单、付款记录和服务交付状态',
      '判断是否符合退费条件并补充客户材料',
      '提交主管审批，争议工单升级给业务负责人',
      '审批通过后同步财务退款并关闭工单'
    ]
  },
  {
    id: 'alarm',
    name: '设备 E03 报警处理',
    scene: '制造运维',
    owner: '设备工程师',
    trigger: '设备连续出现 E03 报警或产线停机',
    status: 'normal',
    usage: 76,
    updatedAt: '昨天 17:40',
    steps: [
      '确认报警设备编号、工位和出现频次',
      '检查传感器线缆、气压和急停状态',
      '执行复位测试并记录报警截图',
      '无法恢复时提交维修升级单'
    ]
  },
  {
    id: 'onboarding',
    name: '新员工入职办理',
    scene: '人事制度',
    owner: 'HRBP',
    trigger: '候选人接受 offer 并确认入职日期',
    status: 'warning',
    usage: 52,
    updatedAt: '3 天前',
    steps: [
      '收集身份证明、银行卡和学历材料',
      '创建企业邮箱、系统账号和知识库权限',
      '安排入职培训与部门导师',
      '完成试用期目标确认'
    ]
  }
]

export const reportCards = [
  {
    id: 'weekly-quality',
    name: '知识库质量周报',
    type: '运营报告',
    range: '2026-04-20 至 2026-04-26',
    status: 'ready',
    owner: '知识库管理员',
    generatedAt: '今天 09:30',
    summary: '覆盖命中率、低评分、未命中问题和知识库健康趋势。'
  },
  {
    id: 'service-review',
    name: '售后问题复盘报告',
    type: '业务复盘',
    range: '最近 30 天',
    status: 'ready',
    owner: '客服主管',
    generatedAt: '昨天 18:10',
    summary: '汇总退费、投诉、维修升级等高频问题和引用来源。'
  },
  {
    id: 'sop-execution',
    name: 'SOP 执行清单',
    type: '流程记录',
    range: '本周',
    status: 'indexing',
    owner: '运营经理',
    generatedAt: '生成中',
    summary: '跟踪 SOP 触发、执行步骤、负责人和异常升级情况。'
  }
]

export const qaLogs = [
  {
    id: 1001,
    question: '客户申请退费怎么处理？',
    answerQuality: '有用',
    knowledgeBase: '售后 SOP 库',
    user: '陈晓',
    role: '客服',
    citations: 2,
    latency: '2.1s',
    status: 'resolved',
    time: '今天 10:33',
    risk: '低'
  },
  {
    id: 1002,
    question: '离职交接需要哪些签字？',
    answerQuality: '未命中',
    knowledgeBase: 'HR 制度库',
    user: '林敏',
    role: 'HRBP',
    citations: 0,
    latency: '1.6s',
    status: 'missed',
    time: '今天 09:52',
    risk: '中'
  },
  {
    id: 1003,
    question: 'E03 报警应该按什么步骤处理？',
    answerQuality: '有用',
    knowledgeBase: '设备维修库',
    user: '周强',
    role: '设备工程师',
    citations: 3,
    latency: '2.8s',
    status: 'resolved',
    time: '昨天 16:18',
    risk: '低'
  },
  {
    id: 1004,
    question: '客户退货处理时效多久？',
    answerQuality: '无用',
    knowledgeBase: '售后 SOP 库',
    user: '吴越',
    role: '客服',
    citations: 1,
    latency: '2.4s',
    status: 'flagged',
    time: '昨天 14:06',
    risk: '高'
  }
]

export const users = [
  {
    id: 1,
    name: '谢捷',
    email: 'xiejie@example.com',
    department: '数字化部',
    role: '超级管理员',
    access: ['全部知识库', '系统设置', '用户管理'],
    status: 'normal',
    lastActive: '刚刚'
  },
  {
    id: 2,
    name: '张三',
    email: 'zhangsan@example.com',
    department: '产品部',
    role: '知识库管理员',
    access: ['产品手册库', '报告中心'],
    status: 'normal',
    lastActive: '今天 14:20'
  },
  {
    id: 3,
    name: '李四',
    email: 'lisi@example.com',
    department: '客服部',
    role: '业务主管',
    access: ['售后 SOP 库', '问答日志'],
    status: 'normal',
    lastActive: '今天 13:48'
  },
  {
    id: 4,
    name: '王五',
    email: 'wangwu@example.com',
    department: '人事部',
    role: '普通员工',
    access: ['HR 制度库'],
    status: 'warning',
    lastActive: '3 天前'
  }
]

export const permissionMatrix = [
  { role: '超级管理员', query: true, upload: true, audit: true, settings: true },
  { role: '知识库管理员', query: true, upload: true, audit: true, settings: false },
  { role: '业务主管', query: true, upload: false, audit: true, settings: false },
  { role: '普通员工', query: true, upload: false, audit: false, settings: false }
]

export const erpSettingDicts = [
  {
    type: 'productType',
    label: '商品类型',
    usage: '商品建档、BOM、订单池分类',
    items: [
      { code: 'FG', name: '成品', status: 'enabled', isDefault: true, sort: 10, referenceCount: 128, updatedAt: '今天 09:12' },
      { code: 'SEMI', name: '半成品', status: 'enabled', isDefault: false, sort: 20, referenceCount: 46, updatedAt: '昨天 17:06' },
      { code: 'RAW', name: '原材料', status: 'enabled', isDefault: false, sort: 30, referenceCount: 214, updatedAt: '昨天 17:05' },
      { code: 'SERVICE', name: '服务项', status: 'disabled', isDefault: false, sort: 40, referenceCount: 8, updatedAt: '2026-04-20' }
    ]
  },
  {
    type: 'unit',
    label: '计量单位',
    usage: '商品资料、报价明细、库存台账',
    items: [
      { code: 'PCS', name: '件', status: 'enabled', isDefault: true, sort: 10, referenceCount: 236, updatedAt: '今天 09:20' },
      { code: 'KG', name: '千克', status: 'enabled', isDefault: false, sort: 20, referenceCount: 58, updatedAt: '昨天 16:10' },
      { code: 'M', name: '米', status: 'enabled', isDefault: false, sort: 30, referenceCount: 34, updatedAt: '昨天 15:32' },
      { code: 'BOX', name: '箱', status: 'disabled', isDefault: false, sort: 40, referenceCount: 12, updatedAt: '2026-04-28' }
    ]
  },
  {
    type: 'currency',
    label: '币种',
    usage: '报价、订单、应收应付',
    items: [
      { code: 'CNY', name: '人民币', status: 'enabled', isDefault: true, sort: 10, referenceCount: 186, updatedAt: '今天 09:18' },
      { code: 'USD', name: '美元', status: 'enabled', isDefault: false, sort: 20, referenceCount: 42, updatedAt: '昨天 11:42' },
      { code: 'EUR', name: '欧元', status: 'enabled', isDefault: false, sort: 30, referenceCount: 15, updatedAt: '2026-04-29' }
    ]
  },
  {
    type: 'taxRate',
    label: '税率',
    usage: '报价含税计算、发票校验',
    items: [
      { code: 'TAX13', name: '13%', status: 'enabled', isDefault: true, sort: 10, referenceCount: 164, updatedAt: '今天 09:16' },
      { code: 'TAX9', name: '9%', status: 'enabled', isDefault: false, sort: 20, referenceCount: 27, updatedAt: '2026-04-26' },
      { code: 'TAX6', name: '6%', status: 'enabled', isDefault: false, sort: 30, referenceCount: 19, updatedAt: '2026-04-26' },
      { code: 'TAX0', name: '免税', status: 'enabled', isDefault: false, sort: 40, referenceCount: 11, updatedAt: '2026-04-22' }
    ]
  },
  {
    type: 'orderPriority',
    label: '订单优先级',
    usage: '订单池、齐套检查、排产排序',
    items: [
      { code: 'URGENT', name: '紧急', status: 'enabled', isDefault: false, sort: 10, referenceCount: 9, updatedAt: '今天 08:50' },
      { code: 'HIGH', name: '高', status: 'enabled', isDefault: false, sort: 20, referenceCount: 31, updatedAt: '今天 08:50' },
      { code: 'NORMAL', name: '普通', status: 'enabled', isDefault: true, sort: 30, referenceCount: 142, updatedAt: '今天 08:50' },
      { code: 'LOW', name: '低', status: 'enabled', isDefault: false, sort: 40, referenceCount: 7, updatedAt: '今天 08:50' }
    ]
  },
  {
    type: 'inventoryTransactionType',
    label: '库存事务类型',
    usage: '库存台账、库存流水、审批审计',
    items: [
      { code: 'PURCHASE_IN', name: '采购入库', status: 'enabled', isDefault: false, sort: 10, referenceCount: 82, updatedAt: '昨天 15:10' },
      { code: 'PRODUCTION_IN', name: '生产入库', status: 'enabled', isDefault: false, sort: 20, referenceCount: 46, updatedAt: '昨天 15:10' },
      { code: 'SALE_OUT', name: '销售出库', status: 'enabled', isDefault: false, sort: 30, referenceCount: 95, updatedAt: '昨天 15:10' },
      { code: 'ADJUSTMENT', name: '库存调整', status: 'enabled', isDefault: true, sort: 40, referenceCount: 18, updatedAt: '昨天 15:10' },
      { code: 'CHECK_PROFIT_LOSS', name: '盘盈盘亏', status: 'enabled', isDefault: false, sort: 50, referenceCount: 12, updatedAt: '昨天 15:10' }
    ]
  }
]

export const erpSettingUsers = [
  {
    id: 1,
    name: '谢捷',
    account: 'xiejie',
    role: '管理员',
    department: '数字化部',
    status: 'enabled',
    lastActive: '刚刚'
  },
  {
    id: 2,
    name: '陈晓',
    account: 'chenxiao',
    role: '业务员',
    department: '销售部',
    status: 'enabled',
    lastActive: '今天 10:33'
  },
  {
    id: 3,
    name: '林敏',
    account: 'linmin',
    role: '计划员',
    department: 'PMC',
    status: 'enabled',
    lastActive: '今天 09:52'
  },
  {
    id: 4,
    name: '周强',
    account: 'zhouqiang',
    role: '仓管员',
    department: '仓储部',
    status: 'enabled',
    lastActive: '昨天 16:18'
  },
  {
    id: 5,
    name: '吴越',
    account: 'wuyue',
    role: '只读用户',
    department: '财务部',
    status: 'disabled',
    lastActive: '3 天前'
  }
]

export const erpSettingRoleMatrix = [
  { role: '管理员', product: true, quote: true, orderPool: true, inventory: true, settings: true, approval: true },
  { role: '业务员', product: true, quote: true, orderPool: true, inventory: false, settings: false, approval: false },
  { role: '计划员', product: true, quote: false, orderPool: true, inventory: true, settings: false, approval: false },
  { role: '仓管员', product: false, quote: false, orderPool: true, inventory: true, settings: false, approval: false },
  { role: '只读用户', product: true, quote: true, orderPool: true, inventory: true, settings: false, approval: false }
]

export const erpApprovalRules = [
  {
    id: 'lowGrossMargin',
    name: '低毛利报价审批',
    metric: 'grossMarginRate',
    threshold: 18,
    thresholdUnit: '%',
    compare: 'lessThan',
    approverRoles: ['管理员', '业务经理'],
    enabled: true,
    description: '报价毛利率低于阈值时，报价单进入待审批，审批通过后才能转为正式报价。',
    previewTemplate: '当报价毛利率 < {threshold}% 时命中，提交给 {roles} 审批。',
    updatedAt: '今天 09:30'
  },
  {
    id: 'inventoryAdjustment',
    name: '库存调整审批',
    metric: 'adjustmentQuantity',
    threshold: 100,
    thresholdUnit: '件',
    compare: 'greaterThan',
    approverRoles: ['仓库主管', '管理员'],
    enabled: true,
    description: '库存调整数量超过阈值时需要审批，用于控制盘点差异、手工调整和异常出入库。',
    previewTemplate: '当单次库存调整数量 > {threshold} 件时命中，提交给 {roles} 审批。',
    updatedAt: '昨天 16:20'
  },
  {
    id: 'productCriticalChange',
    name: '商品关键资料变更审批',
    metric: 'criticalFieldChange',
    threshold: 1,
    thresholdUnit: '项',
    compare: 'greaterThanOrEqual',
    approverRoles: ['主数据管理员', '管理员'],
    enabled: true,
    description: '商品规格、单位、成本、BOM 关联等关键字段变更时进入审批，避免影响报价、库存和生产资料。',
    previewTemplate: '当商品关键字段变更 >= {threshold} 项时命中，提交给 {roles} 审批。',
    updatedAt: '昨天 14:05'
  }
]

export const erpSystemConfig = {
  file: {
    maxUploadSizeMb: 30,
    allowedTypes: ['pdf', 'docx', 'xlsx', 'csv', 'png', 'jpg'],
    virusScan: true,
    rejectExecutable: true
  },
  aiSafety: {
    highRiskWriteConfirm: true,
    autoCreateDraftOnly: true,
    logAiActions: true,
    requireCitationForWrite: true
  }
}

export const erpSettingAuditLogs = [
  { id: 1, operator: '谢捷', action: '调整低毛利阈值为 18%', target: '审批规则', time: '今天 09:30' },
  { id: 2, operator: '谢捷', action: '启用高风险写入人工确认', target: 'AI 安全', time: '昨天 18:12' },
  { id: 3, operator: '陈晓', action: '新增计量单位 M', target: '基础字典', time: '昨天 15:32' }
]
