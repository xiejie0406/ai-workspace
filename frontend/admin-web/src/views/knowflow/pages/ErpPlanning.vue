<template>
  <div class="planning-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产计划</span>
        <h1>订单池与齐套检查</h1>
        <p>MVP 先回答“为什么不能排”：从销售订单草稿推入订单池，检查商品资料、BOM、工艺和库存缺口。</p>
      </div>
      <div class="header-actions">
        <el-button @click="pushSalesDraft">从销售草稿推入</el-button>
        <el-button :icon="Operation" @click="router.push('/knowflow/erp/manufacturing-data')">技术资料</el-button>
        <el-button type="primary" :icon="Refresh" :loading="loadingOrders" @click="loadOrders">刷新订单</el-button>
      </div>
    </header>

    <el-alert
      v-if="apiError"
      type="error"
      show-icon
      :closable="false"
      title="真实接口不可用"
      :description="apiError"
    />

    <section v-if="false" class="summary-grid">
      <article>
        <span>订单池</span>
        <strong>{{ orders.length }}</strong>
        <small>来自后端 API</small>
      </article>
      <article>
        <span>已选订单</span>
        <strong>{{ selectedOrders.length }}</strong>
        <small>参与本次排产</small>
      </article>
      <article>
        <span>物料缺口</span>
        <strong>{{ shortageCount }}</strong>
        <small>MRP 明细</small>
      </article>
      <article>
        <span>当前方案</span>
        <strong>{{ currentPlan?.status || '-' }}</strong>
        <small>{{ currentPlan?.planId || '尚未生成' }}</small>
      </article>
      <article>
        <span>排程任务</span>
        <strong>{{ currentPlan?.taskRows?.length || '-' }}</strong>
        <small>{{ currentPlan?.scheduleMetrics?.[1]?.hint || '生成方案后计算' }}</small>
      </article>
    </section>

    <section class="filter-card">
      <el-input v-model="filters.keyword" placeholder="搜索订单号、客户、商品" clearable />
      <el-select v-model="filters.workshop" placeholder="车间" clearable>
        <el-option label="注塑车间" value="注塑车间" />
        <el-option label="喷涂车间" value="喷涂车间" />
        <el-option label="总装车间" value="总装车间" />
      </el-select>
      <el-select v-model="filters.priority" placeholder="优先级" clearable>
        <el-option label="急单" value="急单" />
        <el-option label="高" value="高" />
        <el-option label="普通" value="普通" />
      </el-select>
      <el-select v-model="filters.readiness" placeholder="齐套状态" clearable>
        <el-option label="可排产" value="可排产" />
        <el-option label="有风险" value="有风险" />
        <el-option label="阻塞" value="阻塞" />
      </el-select>
      <el-button :icon="Search" @click="loadOrders">筛选</el-button>
    </section>

    <section class="stage-switch">
      <button v-for="stage in stages" :key="stage.key" :class="{ active: activeStage === stage.key }" @click="activeStage = stage.key">
        <span>{{ stage.no }}</span>
        <strong>{{ stage.title }}</strong>
        <small>{{ stage.hint }}</small>
      </button>
    </section>

    <section v-if="activeStage === 'readiness'" class="two-col wide-left">
      <main class="panel">
        <div class="panel-title">
          <div>
            <strong>订单池</strong>
            <span>真实接口模式，不再使用前端 mock 兜底。</span>
          </div>
          <div class="panel-actions">
            <el-button @click="selectSchedulableOrders">选择可排订单</el-button>
            <el-button type="primary" :disabled="!selectedOrders.length" :loading="checking" @click="runReadinessCheck">齐套检查</el-button>
          </div>
        </div>
        <el-table ref="orderTableRef" :data="orders" height="460" row-key="id" border size="small" @selection-change="selectedOrders = $event">
          <el-table-column type="selection" width="46" />
          <el-table-column type="expand" width="42">
            <template #default="{ row }">
              <div class="issue-panel">
                <article v-if="!row.issues?.length" class="issue-card ok">
                  <strong>资料齐套</strong>
                  <span>商品资料、BOM、工艺和库存检查均可支撑当前订单进入待排。</span>
                </article>
                <article v-for="issue in row.issues || []" :key="issue.key" class="issue-card" :class="issue.level">
                  <div>
                    <strong>{{ issue.title }}</strong>
                    <span>{{ issue.detail }}</span>
                  </div>
                  <el-button link type="primary" @click="openIssue(issue)">{{ issue.actionText }}</el-button>
                </article>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="orderNo" label="订单号" min-width="120" fixed />
          <el-table-column prop="customer" label="客户" min-width="130" show-overflow-tooltip />
          <el-table-column prop="productName" label="商品" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <el-button link type="primary" @click="openProduct(row)">{{ row.productName || row.productCode || '-' }}</el-button>
            </template>
          </el-table-column>
          <el-table-column prop="qty" label="数量" width="100" />
          <el-table-column prop="dueDate" label="交期" width="110" />
          <el-table-column prop="priority" label="优先级" width="90">
            <template #default="{ row }"><el-tag :type="priorityTag(row.priority)">{{ row.priority }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="productStatus" label="商品资料" width="100">
            <template #default="{ row }"><el-tag :type="statusTag(row.productStatus)">{{ row.productStatus }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="bomStatus" label="BOM" width="90">
            <template #default="{ row }"><el-tag :type="statusTag(row.bomStatus)">{{ row.bomStatus }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="routingStatus" label="工艺" width="90">
            <template #default="{ row }"><el-tag :type="statusTag(row.routingStatus)">{{ row.routingStatus }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="inventoryStatus" label="库存" width="90">
            <template #default="{ row }"><el-tag :type="statusTag(row.inventoryStatus)">{{ row.inventoryStatus }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="readiness" label="齐套状态" width="100">
            <template #default="{ row }"><el-tag :type="readinessTag(row.readiness)">{{ row.readiness }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="risk" label="风险" min-width="220" show-overflow-tooltip />
        </el-table>
      </main>

      <aside class="panel">
        <div class="readiness-score" :class="readinessLevel">
          <span>齐套结果</span>
          <strong>{{ readinessResult?.status || '待检查' }}</strong>
          <small>{{ readinessResult?.text || '选择订单后执行 MRP 齐套检查。' }}</small>
        </div>
        <div class="check-list">
          <article v-for="item in readinessResult?.checks || []" :key="item.name" :class="item.level">
            <div><strong>{{ item.name }}</strong><span>{{ item.detail }}</span></div>
            <em>{{ item.status }}</em>
          </article>
        </div>
        <div v-if="selectedIssues.length" class="fix-entry-list">
          <strong>资料补齐入口</strong>
          <article v-for="issue in selectedIssues" :key="`${issue.orderNo}-${issue.key}`" class="issue-card compact" :class="issue.level">
            <div>
              <strong>{{ issue.orderNo }} · {{ issue.title }}</strong>
              <span>{{ issue.detail }}</span>
            </div>
            <el-button link type="primary" @click="openIssue(issue)">{{ issue.actionText }}</el-button>
          </article>
        </div>
      </aside>
    </section>

    <section v-if="activeStage === 'readiness'" class="panel">
      <div class="panel-title">
        <div><strong>MRP 齐套明细</strong><span>BOM 展开、库存扣减、占用库存、在途量、替代料和缺口。</span></div>
      </div>
      <el-table :data="readinessResult?.materialItems || []" height="260" border size="small">
        <el-table-column prop="orderNo" label="订单" width="120" />
        <el-table-column prop="materialCode" label="物料编码" width="130" />
        <el-table-column prop="materialName" label="物料" min-width="150" />
        <el-table-column prop="requiredQty" label="需求" width="90" />
        <el-table-column prop="availableQty" label="可用" width="90" />
        <el-table-column prop="lockedQty" label="占用" width="90" />
        <el-table-column prop="onOrderQty" label="在途" width="90" />
        <el-table-column prop="shortageQty" label="缺口" width="90" />
        <el-table-column prop="substituteMaterial" label="替代料" width="130" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }"><el-tag :type="materialTag(row.status)">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="suggestion" label="建议" min-width="180" show-overflow-tooltip />
      </el-table>
    </section>

    <section v-else-if="activeStage === 'schedule'" class="two-col">
      <main class="panel">
        <div class="panel-title">
          <div><strong>工序甘特图</strong><span>拖拽任务到其他资源行时会要求填写调整原因并重新检查资源重叠。</span></div>
          <div class="panel-actions">
            <el-button @click="reloadPlanMeta">刷新历史</el-button>
            <el-button type="primary" @click="activeStage = 'adjust'">进入调整</el-button>
          </div>
        </div>
        <div class="gantt-scale">
          <span></span>
          <span v-for="day in currentPlan?.ganttDays || []" :key="day">{{ day }}</span>
        </div>
        <div class="gantt-rows">
          <div v-for="row in currentPlan?.ganttRows || []" :key="row.resource" class="gantt-row" @dragover.prevent @drop="openMoveDialog(row)">
            <div class="resource-cell">
              <strong>{{ row.resource }}</strong>
              <small>{{ row.load }}</small>
            </div>
            <div class="timeline">
              <button
                v-for="task in row.tasks"
                :key="task.id"
                class="gantt-task"
                :class="task.level"
                :style="{ left: `${task.left}%`, width: `${task.width}%` }"
                draggable="true"
                @click.stop="openTaskDetail(task)"
                @dragstart="draggingTask = task"
              >
                <strong>{{ task.title }}</strong>
                <small>{{ task.time }}</small>
              </button>
            </div>
          </div>
        </div>
      </main>
      <aside class="panel">
        <div class="side-metrics">
          <article v-for="metric in currentPlan?.scheduleMetrics || []" :key="metric.label">
            <span>{{ metric.label }}</span>
            <strong>{{ metric.value }}</strong>
            <small>{{ metric.hint }}</small>
          </article>
        </div>
        <div class="ai-note">
          <strong>AI 排程解释</strong>
          <p>{{ currentPlan?.explanation?.text || '生成方案后显示解释。' }}</p>
          <el-input v-model="aiQuestion" size="small" placeholder="追问当前方案" @keyup.enter="askAi" />
          <el-button size="small" type="primary" :loading="aiStreaming" @click="askAi">流式追问</el-button>
          <pre v-if="aiAnswer">{{ aiAnswer }}</pre>
        </div>
      </aside>
    </section>

    <section v-else-if="activeStage === 'adjust'" class="two-col">
      <main class="panel">
        <div class="panel-title">
          <div><strong>人工调整 / AI 建议</strong><span>支持策略复算、锁定任务、采纳 AI 建议、撤销最近调整和查看版本历史。</span></div>
          <div class="panel-actions">
            <el-button :disabled="!currentPlan" @click="undoLast">撤销最近调整</el-button>
            <el-button type="primary" @click="activeStage = 'publish'">发布确认</el-button>
          </div>
        </div>
        <div class="adjust-grid">
          <article v-for="action in adjustmentActions" :key="action.key" :class="{ active: enabledAdjustments.includes(action.key) }">
            <div><strong>{{ action.title }}</strong><p>{{ action.text }}</p></div>
            <el-switch :model-value="enabledAdjustments.includes(action.key)" @change="toggleAdjustment(action.key)" />
          </article>
        </div>
        <el-table :data="currentPlan?.taskRows || []" height="250" border size="small">
          <el-table-column prop="orderNo" label="订单" width="120" />
          <el-table-column prop="operationName" label="工序" min-width="120" />
          <el-table-column prop="resourceName" label="资源" min-width="130" />
          <el-table-column prop="startTime" label="开始" width="140" />
          <el-table-column prop="endTime" label="结束" width="140" />
          <el-table-column prop="level" label="状态" width="100" />
          <el-table-column label="锁定" width="110">
            <template #default="{ row }">
              <el-switch :model-value="row.locked" @change="toggleTaskLock(row, $event)" />
            </template>
          </el-table-column>
        </el-table>
      </main>
      <aside class="panel">
        <el-tabs>
          <el-tab-pane label="AI 建议">
            <div class="mini-list">
              <article v-for="item in aiSuggestions" :key="item.id">
                <strong>{{ item.title }}</strong>
                <span>{{ item.detail }}</span>
                <small>{{ item.impactText }}</small>
                <div class="inline-actions">
                  <el-button link type="primary" @click="acceptSuggestion(item)">采纳</el-button>
                  <el-button link type="info" @click="ignoreSuggestion(item)">忽略</el-button>
                </div>
              </article>
              <el-empty v-if="!aiSuggestions.length" description="生成方案后显示 AI 建议" />
            </div>
          </el-tab-pane>
          <el-tab-pane label="调整历史">
            <div class="mini-list">
              <article v-for="item in adjustments" :key="item.id">
                <strong>{{ item.adjustmentType }}</strong>
                <span>{{ item.impactText }}</span>
                <small>{{ item.createdAt }}</small>
              </article>
            </div>
          </el-tab-pane>
          <el-tab-pane label="版本">
            <div class="mini-list">
              <article v-for="item in versions" :key="item.id">
                <strong>V{{ item.versionNo }} {{ item.versionType }}</strong>
                <span>{{ item.remark }}</span>
                <small>{{ item.createdAt }}</small>
              </article>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </section>

    <section v-else-if="activeStage === 'publish'" class="two-col wide-left">
      <main class="panel">
        <div class="panel-title">
          <div><strong>发布草稿</strong><span>确认发布后生成生产任务、采购催料、仓储备料、销售交期提醒四类草稿单据。</span></div>
          <div class="panel-actions">
            <el-button type="primary" :disabled="!currentPlan || currentPlan?.status === 'published'" @click="publishPlan">确认发布</el-button>
          </div>
        </div>
        <el-tabs>
          <el-tab-pane v-for="group in draftGroups" :key="group.key" :label="group.label">
            <el-table :data="group.rows" height="460" border size="small">
              <el-table-column prop="module" label="模块" width="90" />
              <el-table-column prop="object" label="对象" min-width="150" />
              <el-table-column prop="action" label="动作" min-width="190" />
              <el-table-column prop="owner" label="责任人" width="110" />
              <el-table-column prop="status" label="状态" width="100" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </main>
      <aside class="panel">
        <div class="check-list">
          <article v-for="item in currentPlan?.publishChecks || []" :key="item.name" :class="item.level">
            <div><strong>{{ item.name }}</strong><span>{{ item.detail }}</span></div>
            <em>{{ item.status }}</em>
          </article>
        </div>
      </aside>
    </section>

    <el-dialog v-model="moveDialog.visible" title="拖拽调整原因" width="460px">
      <el-form label-width="92px">
        <el-form-item label="任务">{{ draggingTask?.title }}</el-form-item>
        <el-form-item label="目标资源">{{ moveDialog.resource }}</el-form-item>
        <el-form-item label="原因">
          <el-input v-model="moveDialog.reason" type="textarea" :rows="3" placeholder="例如：插入急单、释放瓶颈、设备维修" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="moveDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmMove">确认调整</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskDetailVisible" title="排程任务详情" width="520px">
      <div v-if="taskDetail" class="task-detail">
        <article><span>订单</span><strong>{{ taskDetail.orderNo }}</strong></article>
        <article><span>工序</span><strong>{{ taskDetail.operationName }}</strong></article>
        <article><span>资源</span><strong>{{ taskDetail.resourceName }}</strong></article>
        <article><span>开始</span><strong>{{ taskDetail.startTime }}</strong></article>
        <article><span>结束</span><strong>{{ taskDetail.endTime }}</strong></article>
        <article><span>状态</span><strong>{{ taskDetail.level }}</strong></article>
        <article class="wide"><span>风险</span><strong>{{ taskDetail.riskText || '暂无风险说明' }}</strong></article>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Operation, Refresh, Search } from '@element-plus/icons-vue'
import {
  acceptPlanningAiSuggestion,
  adjustPlanningPlan,
  checkPlanningReadiness,
  getPlanningAdjustments,
  getPlanningAiSuggestions,
  getPlanningOrders,
  getPlanningPlan,
  getPlanningPublishDrafts,
  getPlanningVersions,
  ignorePlanningAiSuggestion,
  lockPlanningTask,
  movePlanningTask,
  publishPlanningPlan,
  pushSalesDraftToPlanning,
  streamPlanningAiChat,
  undoPlanningAdjustment
} from '@/api/knowflow/erpPlanning.js'

const router = useRouter()
const orderTableRef = ref(null)
const orders = ref([])
const selectedOrders = ref([])
const readinessResult = ref(null)
const currentPlan = ref(null)
const activeStage = ref('readiness')
const loadingOrders = ref(false)
const checking = ref(false)
const apiError = ref('')
const draggingTask = ref(null)
const adjustments = ref([])
const versions = ref([])
const publishDrafts = ref(null)
const aiSuggestions = ref([])
const aiQuestion = ref('')
const aiAnswer = ref('')
const aiStreaming = ref(false)
const taskDetail = ref(null)
const taskDetailVisible = ref(false)
const enabledAdjustments = ref(['lock-rush', 'overtime'])

const filters = reactive({ keyword: '', workshop: '', priority: '', readiness: '' })
const moveDialog = reactive({ visible: false, resource: '', reason: '' })

const stages = [
  { key: 'readiness', no: '01', title: '齐套检查', hint: 'MRP / 风险' },
  { key: 'schedule', no: '02', title: '排程甘特图', hint: '任务 / 资源' },
  { key: 'adjust', no: '03', title: '调整 / AI', hint: '锁定 / 建议' },
  { key: 'publish', no: '04', title: '发布草稿', hint: '生成 / 查看' }
]

const adjustmentActions = [
  { key: 'lock-rush', title: '急单锁定', text: '锁定急单关键窗口，避免自动复算覆盖。' },
  { key: 'overtime', title: '瓶颈加班', text: '对喷涂等瓶颈资源加入加班窗口。' },
  { key: 'outsource', title: '外协释放', text: '将非急单瓶颈工序转为外协建议。' },
  { key: 'postpone-shortage', title: '缺料后置', text: '缺料订单后置并联动采购催料。' }
]

const shortageCount = computed(() => (readinessResult.value?.materialItems || []).filter(item => item.shortageQty > 0).length)
const selectedIssues = computed(() =>
  selectedOrders.value.flatMap(order =>
    (order.issues || []).map(issue => ({
      ...issue,
      orderNo: order.orderNo
    }))
  )
)
const readinessLevel = computed(() => {
  if (readinessResult.value?.status === '阻塞') return 'danger'
  if (readinessResult.value?.status === '有风险') return 'warning'
  if (readinessResult.value?.status === '可排产') return 'ok'
  return 'idle'
})
const draftGroups = computed(() => {
  const drafts = publishDrafts.value
  if (!drafts) return []
  return [
    { key: 'production', label: '生产任务', rows: drafts.productionTasks || [] },
    { key: 'purchase', label: '采购需求', rows: drafts.purchaseRequests || [] },
    { key: 'warehouse', label: '仓储备料', rows: drafts.warehousePrepares || [] },
    { key: 'sales', label: '销售提醒', rows: drafts.salesNotices || [] }
  ].filter(group => group.rows.length)
})

onMounted(loadOrders)
watch(() => ({ ...filters }), loadOrders)

async function loadOrders() {
  loadingOrders.value = true
  apiError.value = ''
  try {
    orders.value = await getPlanningOrders({
      keyword: filters.keyword || undefined,
      workshop: filters.workshop || undefined,
      priority: filters.priority || undefined,
      readiness: filters.readiness || undefined
    })
  } catch (error) {
    orders.value = []
    apiError.value = error?.response?.data?.message || error.message || '请启动后端并确认 MySQL 初始化完成。'
  } finally {
    loadingOrders.value = false
  }
}

async function selectSchedulableOrders() {
  selectedOrders.value = []
  await nextTick()
  orders.value.forEach(order => {
    if (order.readiness === '可排产' || order.readiness === '有风险') {
      orderTableRef.value?.toggleRowSelection(order, true)
    }
  })
}

function planningPayload() {
  return {
    orderIds: selectedOrders.value.map(order => order.id),
    workshop: filters.workshop || undefined,
    dateFrom: '2026-05-02',
    dateTo: '2026-05-08',
    goal: 'delivery',
    adjustments: enabledAdjustments.value
  }
}

async function runReadinessCheck() {
  checking.value = true
  try {
    readinessResult.value = await checkPlanningReadiness(planningPayload())
    await loadOrders()
    activeStage.value = 'readiness'
    ElMessage.success('齐套检查完成，风险原因已刷新。')
  } catch (error) {
    apiError.value = error?.response?.data?.message || error.message
  } finally {
    checking.value = false
  }
}

async function pushSalesDraft() {
  try {
    const { value } = await ElMessageBox.prompt('请输入销售订单草稿 ID', '从销售草稿推入订单池', {
      confirmButtonText: '推入',
      cancelButtonText: '取消',
      inputPattern: /^\d+$/,
      inputErrorMessage: '请输入数字 ID'
    })
    const imported = await pushSalesDraftToPlanning(value)
    await loadOrders()
    ElMessage.success(`已推入 ${imported.length} 条待排订单。`)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    apiError.value = error?.response?.data?.message || error.message
  }
}

function openIssue(issue) {
  router.push({ path: issue.route, query: issue.query || {} })
}

function openProduct(row) {
  router.push({ path: '/knowflow/erp/products', query: { productCode: row.productCode || '' } })
}

function openMoveDialog(row) {
  if (!draggingTask.value || !currentPlan.value?.planId) return
  moveDialog.resource = row.resource
  moveDialog.reason = ''
  moveDialog.visible = true
}

function openTaskDetail(task) {
  taskDetail.value = currentPlan.value?.taskRows?.find(row => row.taskId === task.id) || {
    orderNo: task.orderNo,
    operationName: task.operationName,
    resourceName: '-',
    startTime: task.startTime,
    endTime: task.endTime,
    level: task.level,
    riskText: ''
  }
  taskDetailVisible.value = true
}

async function confirmMove() {
  if (!moveDialog.reason.trim()) {
    ElMessage.warning('请填写调整原因。')
    return
  }
  currentPlan.value = await movePlanningTask(currentPlan.value.planId, draggingTask.value.id, {
    resourceName: moveDialog.resource,
    startTime: draggingTask.value.startTime,
    endTime: draggingTask.value.endTime,
    operatorName: '计划员',
    reason: moveDialog.reason
  })
  moveDialog.visible = false
  draggingTask.value = null
  await reloadPlanMeta()
  ElMessage.success('调整已记录，资源重叠已重新检查。')
}

async function toggleAdjustment(key) {
  enabledAdjustments.value = enabledAdjustments.value.includes(key)
    ? enabledAdjustments.value.filter(item => item !== key)
    : [...enabledAdjustments.value, key]
  if (currentPlan.value?.planId) {
    currentPlan.value = await adjustPlanningPlan(currentPlan.value.planId, planningPayload())
    await reloadPlanMeta()
  }
}

async function toggleTaskLock(row, locked) {
  currentPlan.value = await lockPlanningTask(currentPlan.value.planId, {
    taskId: row.taskId,
    locked,
    reason: locked ? '计划员手动锁定关键任务' : '计划员解除锁定',
    operatorName: '计划员'
  })
  await reloadPlanMeta()
}

async function undoLast() {
  currentPlan.value = await undoPlanningAdjustment(currentPlan.value.planId)
  await reloadPlanMeta()
  ElMessage.success('已撤销最近一次调整。')
}

async function reloadPlanMeta() {
  if (!currentPlan.value?.planId) return
  adjustments.value = await getPlanningAdjustments(currentPlan.value.planId)
  versions.value = await getPlanningVersions(currentPlan.value.planId)
  await loadAiSuggestions()
}

async function loadAiSuggestions() {
  if (!currentPlan.value?.planId) return
  aiSuggestions.value = await getPlanningAiSuggestions(currentPlan.value.planId)
}

async function acceptSuggestion(row) {
  currentPlan.value = await acceptPlanningAiSuggestion(currentPlan.value.planId, row.id)
  await reloadPlanMeta()
}

async function ignoreSuggestion(row) {
  await ignorePlanningAiSuggestion(currentPlan.value.planId, row.id)
  await loadAiSuggestions()
}

async function publishPlan() {
  try {
    const result = await publishPlanningPlan(currentPlan.value.planId)
    publishDrafts.value = result.drafts
    currentPlan.value = await getPlanningPlan(currentPlan.value.planId)
    activeStage.value = 'publish'
    ElMessage.success(result.message || '发布成功，已生成生产、采购、仓储、销售草稿单据。')
  } catch (error) {
    ElMessage.warning(error?.response?.data?.message || '发布失败，请检查排程数据完整性。')
  }
}

let aiController = null
onBeforeUnmount(() => aiController?.abort())
async function askAi() {
  aiController?.abort()
  aiController = new AbortController()
  if (!aiQuestion.value.trim()) return
  aiStreaming.value = true
  aiAnswer.value = ''
  try {
    await streamPlanningAiChat(currentPlan.value.planId, aiQuestion.value, chunk => {
      aiAnswer.value += chunk
    }, aiController.signal)
  } catch (error) {
    if (error.name !== 'AbortError') ElMessage.error(error.message || 'AI追问失败')
  } finally {
    aiStreaming.value = false
  }
}

function priorityTag(value) {
  if (value === '急单') return 'danger'
  if (value === '高') return 'warning'
  return 'info'
}

function readinessTag(value) {
  if (value === '可排产') return 'success'
  if (value === '有风险') return 'warning'
  return 'danger'
}

function statusTag(value) {
  if (value === 'OK') return 'success'
  if (value === '低库存' || value === '待检查') return 'warning'
  return 'danger'
}

function materialTag(value) {
  if (value === '齐套') return 'success'
  if (value === '低库存') return 'warning'
  return 'danger'
}
</script>

<style scoped>
.planning-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-header,
.panel-title,
.filter-card,
.header-actions,
.panel-actions {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
}
.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}
.page-header h1 {
  margin: 4px 0 6px;
  color: #0f172a;
  font-size: 28px;
}
.page-header p,
.panel-title span,
.summary-grid small {
  color: #64748b;
}
.summary-grid,
.stage-switch {
  display: grid;
  gap: 12px;
}
.summary-grid {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}
.stage-switch {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.summary-grid article,
.filter-card,
.panel {
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.summary-grid span,
.summary-grid strong,
.summary-grid small {
  display: block;
}
.summary-grid strong {
  margin: 8px 0;
  color: #0f172a;
  font-size: 24px;
}
.filter-card {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 160px 140px 140px auto;
}
.stage-switch button {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  gap: 4px 10px;
  min-height: 64px;
  padding: 12px;
  text-align: left;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.stage-switch button.active {
  background: #ecfdf5;
  border-color: #14b8a6;
}
.stage-switch span {
  grid-row: span 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  font-weight: 800;
  background: #e2e8f0;
  border-radius: 8px;
}
.two-col {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 14px;
}
.wide-left {
  grid-template-columns: minmax(0, 1fr) 340px;
}
.readiness-score {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.readiness-score.ok {
  background: #ecfdf5;
  border-color: #99f6e4;
}
.readiness-score.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}
.readiness-score.danger {
  background: #fef2f2;
  border-color: #fecaca;
}
.readiness-score strong {
  display: block;
  margin: 8px 0;
  font-size: 24px;
}
.check-list,
.fix-entry-list,
.mini-list,
.gantt-rows {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.issue-panel {
  display: grid;
  gap: 8px;
  padding: 8px 28px;
}
.issue-card {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.issue-card span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}
.issue-card.danger {
  background: #fef2f2;
  border-color: #fecaca;
}
.issue-card.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}
.issue-card.ok {
  background: #ecfdf5;
  border-color: #99f6e4;
}
.fix-entry-list {
  margin-top: 12px;
}
.fix-entry-list > strong {
  color: #0f172a;
  font-size: 14px;
}
.issue-card.compact {
  align-items: flex-start;
  padding: 10px;
}
.check-list article,
.mini-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.check-list article {
  display: flex;
  justify-content: space-between;
}
.check-list span,
.mini-list span,
.mini-list small {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}
.inline-actions {
  display: flex;
  gap: 8px;
  margin-top: 6px;
}
.task-detail {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.task-detail article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.task-detail article.wide {
  grid-column: 1 / -1;
}
.task-detail span,
.task-detail strong {
  display: block;
}
.task-detail span {
  color: #64748b;
  font-size: 12px;
}
.gantt-scale {
  display: grid;
  grid-template-columns: 120px repeat(6, minmax(0, 1fr));
  gap: 8px;
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
}
.gantt-row {
  display: grid;
  grid-template-columns: 120px minmax(0, 1fr);
  gap: 8px;
  align-items: center;
}
.resource-cell strong,
.resource-cell small {
  display: block;
}
.resource-cell small {
  color: #64748b;
  font-size: 12px;
}
.timeline {
  position: relative;
  min-height: 58px;
  overflow: hidden;
  background: repeating-linear-gradient(90deg, #f8fafc 0, #f8fafc calc(16.666% - 1px), #e2e8f0 calc(16.666% - 1px), #e2e8f0 16.666%);
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.gantt-task {
  position: absolute;
  top: 9px;
  min-width: 78px;
  height: 40px;
  padding: 5px 8px;
  color: #fff;
  text-align: left;
  background: #2563eb;
  border: 0;
  border-radius: 8px;
  cursor: grab;
}
.gantt-task strong,
.gantt-task small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gantt-task small {
  font-size: 11px;
  opacity: 0.9;
}
.gantt-task.locked {
  background: #0f766e;
}
.gantt-task.bottleneck,
.gantt-task.warning {
  background: #d97706;
}
.gantt-task.blocked,
.gantt-task.conflict {
  background: #dc2626;
}
.gantt-task.overtime {
  background: #7c3aed;
}
.gantt-task.outsourced,
.gantt-task.manual {
  background: #0891b2;
}
.side-metrics,
.adjust-grid,
.score-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.side-metrics article,
.adjust-grid article,
.score-grid article {
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.score-grid {
  grid-template-columns: repeat(5, minmax(0, 1fr));
  margin-bottom: 12px;
}
.score-grid article.ok {
  background: #ecfdf5;
  border-color: #99f6e4;
}
.score-grid article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}
.score-grid article.danger {
  background: #fef2f2;
  border-color: #fecaca;
}
.score-grid strong {
  display: block;
  margin: 6px 0;
  color: #0f172a;
  font-size: 20px;
}
.score-grid small {
  color: #64748b;
}
.adjust-grid article {
  display: flex;
  justify-content: space-between;
}
.adjust-grid article.active {
  background: #ecfdf5;
  border-color: #99f6e4;
}
.side-metrics strong {
  display: block;
  margin: 6px 0;
  font-size: 20px;
}
.ai-note {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 14px;
  padding: 12px;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 8px;
}
.ai-note pre {
  max-height: 180px;
  padding: 10px;
  overflow: auto;
  white-space: pre-wrap;
  background: #fff;
  border-radius: 8px;
}
@media (max-width: 1200px) {
  .summary-grid,
  .stage-switch,
  .filter-card,
  .two-col,
  .side-metrics,
  .adjust-grid,
  .score-grid {
    grid-template-columns: 1fr;
  }
  .gantt-scale {
    display: none;
  }
  .gantt-row {
    grid-template-columns: 1fr;
  }
}
</style>
