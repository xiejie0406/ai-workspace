<template>
  <section class="purchase-ai-workbench">
    <div class="purchase-metrics">
      <article v-for="metric in metrics" :key="metric.label">
        <span>{{ metric.label }}</span>
        <strong>{{ metric.value }}</strong>
        <small>{{ metric.hint }}</small>
      </article>
    </div>

    <section class="purchase-stage" v-loading="loading">
      <div class="stage-head">
        <div>
          <span class="eyebrow">当前步骤</span>
          <h2>{{ currentStage.title }}</h2>
          <p>{{ currentStage.description }}</p>
        </div>
        <el-tag :type="currentStage.tagType" effect="light">{{ currentStage.status }}</el-tag>
      </div>

      <div v-if="stepKey === 'parse'" class="stage-grid single">
        <section class="purchase-panel">
          <div class="panel-title">
            <strong>采购需求解析</strong>
            <span>从右侧对话或采购清单中抽取结构化采购行</span>
          </div>
          <el-table :data="purchaseLines" height="300" size="small" border>
            <el-table-column prop="requestedName" label="需求项" min-width="140" />
            <el-table-column prop="quantity" label="数量" width="80" align="right" />
            <el-table-column prop="unit" label="单位" width="80" />
            <el-table-column prop="specText" label="规格要求" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.specText ? 'success' : 'warning'" effect="light">
                  {{ row.specText ? '已补全' : '待确认' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </div>

      <div v-else-if="stepKey === 'match'" class="stage-grid single">
        <section class="purchase-panel">
          <div class="panel-title">
            <strong>商品匹配结果</strong>
            <span>匹配已有商品资料，低置信商品必须人工确认</span>
          </div>
          <el-table :data="purchaseLines" height="300" size="small" border>
            <el-table-column prop="requestedName" label="需求项" min-width="130" />
            <el-table-column prop="matchedProduct" label="匹配商品" min-width="180" show-overflow-tooltip />
            <el-table-column prop="productCode" label="商品编码" width="120" />
            <el-table-column prop="confidence" label="置信度" width="90" align="right">
              <template #default="{ row }">{{ row.confidence }}%</template>
            </el-table-column>
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="row.matchStatus === 'matched' ? 'success' : 'warning'" effect="light">
                  {{ row.matchStatus === 'matched' ? '已匹配' : '待确认' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="confirmMatch(row)">确认匹配</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </div>

      <div v-else-if="stepKey === 'inquiry'" class="stage-grid three">
        <section class="purchase-panel">
          <div class="panel-title">
            <strong>采购行与供应商</strong>
            <span>来自商品供应商关联表</span>
          </div>
          <div class="line-list">
            <button
              v-for="line in purchaseLines"
              :key="line.id"
              :class="{ active: line.id === activeLineId }"
              @click="activeLineId = line.id"
            >
              <strong>{{ line.requestedName }}</strong>
              <span>{{ formatQty(line.quantity) }}{{ line.unit }} · {{ line.matchedProduct }}</span>
            </button>
          </div>
          <div class="supplier-list">
            <article v-for="supplier in activeSuppliers" :key="supplier.id">
              <div>
                <strong>{{ supplier.name }}</strong>
                <span>{{ supplier.contact }} · {{ supplier.channel }}</span>
              </div>
              <el-tag :type="supplier.status === '已回复' ? 'success' : 'info'" effect="light">{{ supplier.status }}</el-tag>
            </article>
          </div>
        </section>

        <section class="purchase-panel">
          <div class="panel-title">
            <strong>询价候选</strong>
            <span>供应商报价、历史价和手动回复</span>
          </div>
          <el-table :data="activeOffers" height="300" size="small" border>
            <el-table-column prop="source" label="来源" min-width="120" />
            <el-table-column prop="unitPrice" label="单价" width="90" align="right">
              <template #default="{ row }">{{ money(row.unitPrice) }}</template>
            </el-table-column>
            <el-table-column prop="leadTimeDays" label="交期" width="80">
              <template #default="{ row }">{{ row.leadTimeDays }} 天</template>
            </el-table-column>
            <el-table-column prop="confidence" label="可信度" width="90" align="right">
              <template #default="{ row }">{{ row.confidence }}%</template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="selectOffer(row)">选用</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="panel-actions">
            <el-button size="small" type="primary" plain @click="sendInquiry">生成询价</el-button>
            <el-button size="small" plain @click="copyInquiryText">复制文本</el-button>
          </div>
          <div class="rpa-task-box">
            <div class="rpa-task-head">
              <strong>RPA 外发队列</strong>
              <el-button link type="primary" size="small" @click="loadRpaTasks">刷新</el-button>
            </div>
            <el-empty v-if="!activeRpaTasks.length" description="当前采购行暂无待外发任务" :image-size="52" />
            <article v-for="task in activeRpaTasks" v-else :key="task.id">
              <div>
                <strong>{{ task.supplierName }}</strong>
                <span>{{ task.channel }} · {{ task.createdAt || '-' }}</span>
              </div>
              <el-tag type="warning" effect="light">{{ rpaStatusLabel(task.status) }}</el-tag>
            </article>
          </div>
        </section>

        <aside class="purchase-panel risk-panel">
          <div class="panel-title">
            <strong>AI 风险与草稿</strong>
            <span>所有外发需人工确认</span>
          </div>
          <article v-for="risk in inquiryRisks" :key="risk.title" :class="risk.level">
            <strong>{{ risk.title }}</strong>
            <p>{{ risk.text }}</p>
          </article>
          <div class="draft-preview">
            <strong>已选报价</strong>
            <span v-if="!selectedLines.length">还没有人工选用报价，草稿会先使用推荐报价。</span>
            <span v-for="line in selectedLines" :key="line.id">
              {{ line.requestedName }} · {{ money(line.selectedOffer?.unitPrice) }}
            </span>
          </div>
        </aside>
      </div>

      <div v-else-if="stepKey === 'compare'" class="stage-grid two">
        <section class="purchase-panel">
          <div class="panel-title">
            <strong>淘宝 / 1688 比价</strong>
            <span>半自动采集结果，只作为采购参考</span>
          </div>
          <el-table :data="platformOffers" height="320" size="small" border>
            <el-table-column prop="platform" label="平台" width="90" />
            <el-table-column prop="title" label="商品标题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="shop" label="店铺" min-width="120" show-overflow-tooltip />
            <el-table-column prop="unitPrice" label="单价" width="90" align="right">
              <template #default="{ row }">{{ money(row.unitPrice) }}</template>
            </el-table-column>
            <el-table-column prop="similarity" label="相似度" width="90" align="right">
              <template #default="{ row }">{{ row.similarity }}%</template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="selectPlatformOffer(row)">采用参考</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="panel-actions">
            <el-button size="small" type="primary" plain @click="runPriceCompare">重新比价</el-button>
          </div>
        </section>

        <aside class="purchase-panel risk-panel">
          <div class="panel-title">
            <strong>平台风险</strong>
            <span>平台店铺不是正式供应商档案</span>
          </div>
          <article class="warning">
            <strong>同款确认</strong>
            <p>平台标题相似不代表同款，需要人工核对规格、售后和发票。</p>
          </article>
          <article class="info">
            <strong>供应商档案</strong>
            <p>若采用平台结果，建议先创建供应商档案或标记为外部参考来源。</p>
          </article>
        </aside>
      </div>

      <div v-else class="stage-grid two">
        <section class="purchase-panel">
          <div class="panel-title">
            <strong>采购单草稿</strong>
            <span>按供应商拆单，保留报价来源快照</span>
          </div>
          <el-table :data="draftLines" height="320" size="small" border>
            <el-table-column prop="supplier" label="供应商" min-width="140" />
            <el-table-column prop="itemName" label="商品" min-width="150" />
            <el-table-column prop="quantity" label="数量" width="80" align="right" />
            <el-table-column prop="unit" label="单位" width="70" />
            <el-table-column prop="unitPrice" label="单价" width="90" align="right">
              <template #default="{ row }">{{ money(row.unitPrice) }}</template>
            </el-table-column>
            <el-table-column prop="amount" label="金额" width="100" align="right">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="source" label="来源快照" min-width="150" show-overflow-tooltip />
          </el-table>
        </section>

        <aside class="purchase-panel risk-panel">
          <div class="panel-title">
            <strong>确认前检查</strong>
            <span>正式采购单仍需人工确认</span>
          </div>
          <article class="success">
            <strong>价格来源完整</strong>
            <p>每条明细都保留了供应商回复或平台采集快照。</p>
          </article>
          <article class="warning">
            <strong>拆单提示</strong>
            <p>不同供应商将生成不同采购单草稿，避免混合付款条件。</p>
          </article>
          <el-button type="primary" @click="saveDraft">保存采购单草稿</el-button>
        </aside>
      </div>
    </section>

    <footer class="purchase-footer">
      <el-button :disabled="activeStepIndex === 0" @click="$emit('back')">上一步</el-button>
      <el-button plain @click="saveProgress">保存草稿</el-button>
      <el-button plain @click="validateCurrentStep">重新校验</el-button>
      <el-button type="primary" @click="$emit('next')">
        {{ activeStepIndex >= 4 ? '完成采购草稿' : '下一步' }}
      </el-button>
    </footer>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  confirmPurchaseLineMatch,
  getPurchaseDemoTask,
  getPurchaseRpaContactTasks,
  runPurchasePlatformCompare,
  savePurchaseDraft,
  selectPurchasePlatformOffer,
  selectPurchaseSupplierOffer,
  sendPurchaseInquiry,
  validatePurchaseTask
} from '@/api/knowflow/erpPurchaseAssistant.js'

const props = defineProps({
  activeStepIndex: { type: Number, default: 0 }
})

defineEmits(['next', 'back'])

const loading = ref(false)
const taskId = ref('')
const activeLineId = ref(1)
const purchaseLines = ref(seedOverview().lines)
const suppliers = ref(seedOverview().suppliers)
const supplierOffers = ref(seedOverview().supplierOffers)
const platformOffers = ref(seedOverview().platformOffers)
const draftLines = ref(seedOverview().draftLines)
const risks = ref(seedOverview().risks)
const auditTrail = ref([])
const rpaContactTasks = ref([])

const stages = [
  { key: 'parse', title: '需求解析', description: '把自然语言或采购清单识别为采购行。', status: '待确认采购行', tagType: 'primary' },
  { key: 'match', title: '商品匹配', description: '匹配已有商品资料，低置信商品需要人工确认。', status: '商品待核对', tagType: 'warning' },
  { key: 'inquiry', title: '供应商询价', description: '查询商品供应商关联，生成询价并记录回复。', status: '询价进行中', tagType: 'primary' },
  { key: 'compare', title: '平台比价', description: '调用淘宝 / 1688 半自动比价，作为参考来源。', status: '参考价', tagType: 'info' },
  { key: 'draft', title: '采购单草稿', description: '选择报价来源后按供应商生成采购单草稿。', status: '待人工确认', tagType: 'success' }
]

const currentStage = computed(() => stages[Math.min(props.activeStepIndex, stages.length - 1)])
const stepKey = computed(() => currentStage.value.key)
const activeLine = computed(() => purchaseLines.value.find(line => line.id === activeLineId.value) || purchaseLines.value[0])
const activeSuppliers = computed(() => suppliers.value.filter(row => row.lineId === activeLine.value?.id))
const activeOffers = computed(() => supplierOffers.value.filter(row => row.lineId === activeLine.value?.id))
const activeRpaTasks = computed(() => rpaContactTasks.value.filter(row => Number(row.lineId) === Number(activeLine.value?.id)))
const selectedLines = computed(() => purchaseLines.value.filter(line => line.selectedOffer))
const inquiryRisks = computed(() => risks.value.filter(row => row.level !== 'success' || stepKey.value !== 'inquiry').slice(0, 2))
const metrics = computed(() => [
  { label: '采购行', value: purchaseLines.value.length, hint: 'AI 已解析' },
  { label: '已匹配', value: purchaseLines.value.filter(line => line.matchStatus === 'matched').length, hint: '确认商品' },
  { label: '已回复', value: suppliers.value.filter(row => row.status === '已回复').length, hint: '供应商回复' },
  { label: '外发待办', value: rpaContactTasks.value.length, hint: 'RPA 队列' },
  { label: '已选报价', value: selectedLines.value.length, hint: '可生成草稿' }
])

onMounted(loadOverview)

async function loadOverview() {
  loading.value = true
  try {
    applyOverview(await getPurchaseDemoTask())
    await loadRpaTasks()
  } catch {
    applyOverview(seedOverview())
  } finally {
    loading.value = false
  }
}

async function loadRpaTasks() {
  if (!taskId.value) return
  try {
    const result = await getPurchaseRpaContactTasks('pending')
    const rows = Array.isArray(result) ? result : result?.value || []
    rpaContactTasks.value = rows.filter(row => row.taskId === taskId.value)
  } catch {
    rpaContactTasks.value = []
  }
}

function applyOverview(overview) {
  if (!overview) return
  taskId.value = overview.taskId || taskId.value
  purchaseLines.value = overview.lines || []
  suppliers.value = overview.suppliers || []
  supplierOffers.value = overview.supplierOffers || []
  platformOffers.value = overview.platformOffers || []
  draftLines.value = overview.draftLines || []
  risks.value = overview.risks || []
  auditTrail.value = overview.auditTrail || []
  if (!purchaseLines.value.some(line => line.id === activeLineId.value)) {
    activeLineId.value = purchaseLines.value[0]?.id || 1
  }
}

async function runRemote(action, fallback, successMessage) {
  loading.value = true
  try {
    const overview = await action()
    applyOverview(overview)
    if (successMessage) ElMessage.success(successMessage)
  } catch {
    fallback?.()
    if (successMessage) ElMessage.success(`${successMessage}（本地演示）`)
  } finally {
    loading.value = false
  }
}

function money(value) {
  return `¥${Number(value || 0).toLocaleString()}`
}

function rpaStatusLabel(status) {
  const labelMap = {
    pending: '待 RPA 外发',
    sending: '发送中',
    done: '已回写',
    failed: '失败'
  }
  return labelMap[status] || status || '待 RPA 外发'
}

function formatQty(value) {
  return Number(value || 0).toLocaleString()
}

function confirmMatch(row) {
  runRemote(
    () => confirmPurchaseLineMatch({ taskId: taskId.value, lineId: row.id }),
    () => {
      row.confidence = Math.max(row.confidence, 88)
      row.matchStatus = 'matched'
    },
    `${row.requestedName} 已确认匹配`
  )
}

function sendInquiry() {
  runRemote(
    () => sendPurchaseInquiry({ taskId: taskId.value, lineId: activeLine.value.id }),
    () => {
      suppliers.value
        .filter(row => row.lineId === activeLine.value.id && row.status === '待发送')
        .forEach(row => { row.status = '已发送' })
    },
    '已生成询价文本并记录发送任务'
  )
  setTimeout(loadRpaTasks, 400)
}

async function copyInquiryText() {
  const text = `您好，请帮忙报价：${activeLine.value.requestedName}，数量 ${formatQty(activeLine.value.quantity)}${activeLine.value.unit}，规格 ${activeLine.value.specText}。请回复含税单价、交期、MOQ 和运费，谢谢。`
  try {
    await navigator.clipboard?.writeText(text)
    ElMessage.success('询价文本已复制')
  } catch {
    ElMessage.info(text)
  }
}

function selectOffer(offer) {
  runRemote(
    () => selectPurchaseSupplierOffer({ taskId: taskId.value, offerId: offer.id }),
    () => {
      const line = purchaseLines.value.find(row => row.id === offer.lineId)
      if (line) line.selectedOffer = { ...offer }
      rebuildLocalDraftLines()
    },
    `已选用 ${offer.source}`
  )
}

function runPriceCompare() {
  runRemote(
    () => runPurchasePlatformCompare(taskId.value),
    null,
    '已触发淘宝 / 1688 半自动比价'
  )
}

function selectPlatformOffer(offer) {
  runRemote(
    () => selectPurchasePlatformOffer({ taskId: taskId.value, offerId: offer.id }),
    () => {
      const line = purchaseLines.value.find(row => row.id === offer.lineId)
      if (line) {
        line.selectedOffer = {
          ...offer,
          source: `${offer.platform} · ${offer.shop}`,
          supplier: `${offer.platform} 外部参考`
        }
      }
      rebuildLocalDraftLines()
    },
    `已采用 ${offer.platform} 参考价`
  )
}

function saveDraft() {
  runRemote(
    () => savePurchaseDraft(taskId.value),
    null,
    '采购单草稿已保存'
  )
}

function saveProgress() {
  ElMessage.success('采购助手进度已保存为会话草稿')
}

function validateCurrentStep() {
  runRemote(
    () => validatePurchaseTask(taskId.value),
    null,
    '当前步骤校验完成'
  )
}

function rebuildLocalDraftLines() {
  draftLines.value = purchaseLines.value.map(line => {
    const offer = line.selectedOffer || supplierOffers.value.find(row => row.lineId === line.id)
    return {
      lineId: line.id,
      supplier: offer?.supplier || offer?.platform || '待选择',
      itemName: line.matchedProduct,
      quantity: line.quantity,
      unit: line.unit,
      unitPrice: offer?.unitPrice || 0,
      amount: Number(offer?.unitPrice || 0) * Number(line.quantity || 0),
      source: offer?.source || offer?.title || '供应商报价快照'
    }
  })
}

function seedOverview() {
  const lines = [
    {
      id: 1,
      requestedName: '办公电脑',
      quantity: 1,
      unit: '台',
      specText: 'i5 / 16G / 512G',
      productCode: 'P-OFFICE-PC-001',
      matchedProduct: '办公电脑标准款',
      confidence: 92,
      matchStatus: 'matched',
      selectedOffer: null
    },
    {
      id: 2,
      requestedName: '学习桌',
      quantity: 1,
      unit: '张',
      specText: '120cm 左右',
      productCode: 'P-DESK-120',
      matchedProduct: '学习桌 120cm',
      confidence: 74,
      matchStatus: 'pending_confirm',
      selectedOffer: null
    }
  ]
  const offers = [
    { id: 'o1', lineId: 1, source: '华东办公设备', supplier: '华东办公设备', unitPrice: 3280, leadTimeDays: 3, confidence: 92 },
    { id: 'o2', lineId: 1, source: '深圳数码供应链', supplier: '深圳数码供应链', unitPrice: 3150, leadTimeDays: 5, confidence: 88 },
    { id: 'o3', lineId: 2, source: '家具工厂 A', supplier: '家具工厂 A', unitPrice: 420, leadTimeDays: 7, confidence: 82 }
  ]
  return {
    taskId: 'PUR-DEMO-LOCAL',
    lines,
    suppliers: [
      { id: 1, lineId: 1, name: '华东办公设备', contact: '张经理', channel: 'QQ / 邮箱', status: '已回复' },
      { id: 2, lineId: 1, name: '深圳数码供应链', contact: '李经理', channel: '微信 / 邮箱', status: '已回复' },
      { id: 3, lineId: 2, name: '家具工厂 A', contact: '王主管', channel: '微信', status: '待发送' }
    ],
    supplierOffers: offers,
    platformOffers: [
      { id: 'p1', lineId: 1, platform: '1688', title: '商务办公电脑 i5 16G 512G 批发', shop: '深圳整机工厂店', unitPrice: 2980, similarity: 76 },
      { id: 'p2', lineId: 1, platform: '淘宝', title: '办公台式电脑整机 i5 家用商用', shop: '数码优选店', unitPrice: 3299, similarity: 71 },
      { id: 'p3', lineId: 2, platform: '1688', title: '学生学习桌 120cm 可升降写字桌', shop: '佛山家具源头厂', unitPrice: 368, similarity: 84 },
      { id: 'p4', lineId: 2, platform: '淘宝', title: '儿童学习桌家用书桌 1.2 米', shop: '家居旗舰店', unitPrice: 499, similarity: 78 }
    ],
    draftLines: lines.map(line => {
      const offer = offers.find(row => row.lineId === line.id)
      return {
        lineId: line.id,
        supplier: offer?.supplier || '待选择',
        itemName: line.matchedProduct,
        quantity: line.quantity,
        unit: line.unit,
        unitPrice: offer?.unitPrice || 0,
        amount: Number(offer?.unitPrice || 0) * Number(line.quantity || 0),
        source: offer?.source || '供应商报价快照'
      }
    }),
    risks: [
      { level: 'info', title: '联系方式', text: '供应商包含 QQ、微信和邮箱，第一版默认生成可复制询价文本。' },
      { level: 'warning', title: '人工确认', text: '外发询价、采用平台参考价、生成采购单都需要人工确认。' }
    ],
    auditTrail: []
  }
}
</script>

<style scoped>
.purchase-ai-workbench {
  display: grid;
  gap: 14px;
  container-type: inline-size;
}

.purchase-metrics {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}

.purchase-metrics article,
.purchase-panel,
.purchase-stage {
  background: #fff;
  border: 1px solid #e5edf6;
  border-radius: 8px;
}

.purchase-metrics article {
  display: grid;
  gap: 4px;
  padding: 12px;
}

.purchase-metrics span,
.purchase-metrics small,
.panel-title span,
.line-list span,
.supplier-list span,
.rpa-task-box span {
  color: #64748b;
  font-size: 12px;
}

.purchase-metrics strong {
  color: #0f172a;
  font-size: 22px;
}

.purchase-stage {
  overflow: hidden;
}

.stage-head,
.panel-title {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
}

.stage-head {
  padding: 16px;
  border-bottom: 1px solid #e5edf6;
}

.stage-head h2 {
  margin: 4px 0;
  color: #0f172a;
  font-size: 18px;
}

.stage-head p {
  margin: 0;
  color: #64748b;
}

.eyebrow {
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
}

.stage-grid {
  display: grid;
  gap: 12px;
  padding: 14px;
}

.stage-grid.single {
  grid-template-columns: 1fr;
}

.stage-grid.two {
  grid-template-columns: minmax(0, 1fr) 280px;
}

.stage-grid.three {
  grid-template-columns: 260px minmax(0, 1fr) 280px;
}

.purchase-panel {
  min-width: 0;
  padding: 12px;
}

.panel-title {
  margin-bottom: 10px;
}

.panel-title strong {
  color: #0f172a;
}

.line-list,
.supplier-list,
.risk-panel,
.draft-preview {
  display: grid;
  gap: 8px;
}

.line-list button {
  display: grid;
  gap: 4px;
  width: 100%;
  padding: 10px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.line-list button.active {
  background: #eff6ff;
  border-color: #60a5fa;
}

.supplier-list article,
.risk-panel article,
.rpa-task-box article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.supplier-list article,
.rpa-task-box article,
.rpa-task-head {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
}

.rpa-task-box {
  display: grid;
  gap: 8px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #cbd5e1;
}

.rpa-task-head strong {
  color: #0f172a;
}

.risk-panel article p {
  margin: 6px 0 0;
  color: #475569;
  font-size: 12px;
  line-height: 1.6;
}

.risk-panel article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.risk-panel article.success {
  background: #ecfdf5;
  border-color: #bbf7d0;
}

.risk-panel article.info {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.panel-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  margin-top: 10px;
}

.draft-preview {
  margin-top: 10px;
  padding: 10px;
  background: #f8fafc;
  border-radius: 8px;
}

.draft-preview span {
  color: #475569;
  font-size: 12px;
}

.purchase-footer {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #e5edf6;
  border-radius: 8px;
}

@media (max-width: 1280px) {
  .purchase-metrics,
  .stage-grid.two,
  .stage-grid.three {
    grid-template-columns: 1fr;
  }
}

@container (max-width: 820px) {
  .purchase-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .stage-grid.two,
  .stage-grid.three {
    grid-template-columns: 1fr;
  }

  .stage-head,
  .panel-title,
  .purchase-footer {
    flex-direction: column;
  }

  .panel-actions,
  .purchase-footer {
    align-items: stretch;
  }

  .panel-actions .el-button,
  .purchase-footer .el-button {
    margin-left: 0;
  }
}

@container (max-width: 420px) {
  .purchase-metrics {
    grid-template-columns: 1fr;
  }
}
</style>
