<template>
  <div>
    <KfPageHeader :title="meta.title" :description="meta.description">
      <el-button type="primary" :icon="Plus">{{ meta.action }}</el-button>
    </KfPageHeader>

    <section class="placeholder-panel">
      <div class="placeholder-icon">
        <el-icon><component :is="meta.icon" /></el-icon>
      </div>
      <h2>{{ meta.title }}路线图</h2>
      <p>{{ meta.note }}</p>
      <div class="todo-list">
        <div v-for="item in meta.todos" :key="item">
          <span></span>
          {{ item }}
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import {
  Calendar,
  ChatLineRound,
  DataAnalysis,
  DocumentChecked,
  Money,
  Operation,
  Plus,
  Setting,
  User,
  Van
} from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'

const route = useRoute()

const pageMap = {
  SopAssistant: {
    title: 'SOP 助手',
    description: '将流程类问题转成可执行步骤清单，并支持导出执行记录。',
    action: '生成 SOP',
    icon: Operation,
    note: '第一版先确认独立页面方向，后续接入流程库和执行清单。',
    todos: ['流程问题识别', '步骤清单输出', '异常升级条件', '执行记录 PDF']
  },
  Reports: {
    title: '报告中心',
    description: '集中管理问答报告、客户问题汇总和 SOP 执行清单。',
    action: '生成报告',
    icon: DocumentChecked,
    note: '报告中心会复用当前 PDF 工具，并增加生成进度与预览。',
    todos: ['问答会话报告', '客户问题汇总', 'SOP 执行清单', 'PDF 下载']
  },
  QaLogs: {
    title: '问答日志',
    description: '查看问题、答案、引用、反馈和耗时，形成知识库优化闭环。',
    action: '导出日志',
    icon: ChatLineRound,
    note: '该页面会围绕问答记录、质量标记、知识缺口和导出审计形成运营闭环。',
    todos: ['多维筛选', '详情抽屉', '标记知识缺口', '导出 CSV']
  },
  UsersPermissions: {
    title: '用户与权限',
    description: '按角色、部门和知识库管理访问权限。',
    action: '新增用户',
    icon: User,
    note: '真实 RBAC 放到第三批，先保留页面入口和权限矩阵设计。',
    todos: ['用户列表', '角色管理', '知识库级权限', '禁用用户']
  },
  Settings: {
    title: '系统设置',
    description: '配置模型、Embedding、检索参数和私有化部署选项。',
    action: '保存配置',
    icon: Setting,
    note: '模型配置需要后端支持，前端先按 Element Plus 表单方案设计。',
    todos: ['模型配置', 'API Key 测试', '分块参数', '安全设置']
  }
}

pageMap.ErpQuotes = {
  title: '报价',
  description: '管理客户询价、报价单、报价策略、成本核算和报价审批。',
  action: '新建报价',
  icon: Money,
  note: '报价模块后续会承接 AI 报价助手生成的报价草稿，并形成正式 ERP 报价单。',
  todos: ['客户询价列表', '报价单明细', '价格策略', '审批与导出']
}

pageMap.ErpPlanning = {
  title: '排产',
  description: '管理订单排程、资源负荷、工艺路线、交期风险和计划发布。',
  action: '新建排程',
  icon: Calendar,
  note: '排产模块后续会承接 AI 排产助手输出的排程建议。',
  todos: ['订单池', '工艺路线', '产能日历', '排程甘特图']
}

pageMap.ErpWarehouse = {
  title: '仓库',
  description: '管理库存、入库、出库、调拨、盘点和库存预警。',
  action: '新建单据',
  icon: Van,
  note: '仓库模块后续会承接 AI 仓储助手的库存调整和出入库建议。',
  todos: ['库存台账', '入库单', '出库单', '盘点调整']
}

pageMap.ErpFinance = {
  title: '财务',
  description: '管理应收、应付、成本、利润、开票和财务报表。',
  action: '查看报表',
  icon: DataAnalysis,
  note: '财务模块先保留入口，后续与报价、订单、库存和生产成本联动。',
  todos: ['应收应付', '成本核算', '利润分析', '开票记录']
}

const meta = computed(() => {
  if (route.meta?.placeholder) {
    return {
      action: '新建',
      icon: route.meta.icon || Operation,
      todos: [],
      ...route.meta.placeholder
    }
  }
  return pageMap[route.meta.knowflowSourceName] || pageMap.SopAssistant
})
</script>

<style scoped>
.placeholder-panel {
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  min-height: 520px;
  padding: 32px;
  text-align: center;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.placeholder-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  color: #0f766e;
  font-size: 34px;
  background: #ecfeff;
  border-radius: 16px;
}

h2 {
  margin: 20px 0 8px;
  color: #172033;
  font-size: 22px;
}

p {
  max-width: 620px;
  margin: 0;
  color: #64748b;
}

.todo-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 220px));
  gap: 10px;
  margin-top: 24px;
}

.todo-list div {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 12px;
  color: #334155;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.todo-list span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #14b8a6;
}

@media (max-width: 720px) {
  .todo-list {
    grid-template-columns: 1fr;
  }
}
</style>
