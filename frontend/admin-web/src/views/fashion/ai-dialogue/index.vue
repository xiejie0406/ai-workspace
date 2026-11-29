<template>
  <div class="app-container ai-dialogue">
    <div class="page-heading">
      <div>
        <h1>AI 对话测试</h1>
        <p>用业务样例测试需求分析、商品属性建议和选品搭配。</p>
      </div>
    </div>
    <div class="workspace">
      <el-card shadow="never">
        <template #header>
          <div class="panel-header">
            <h2>测试对话</h2>
            <el-button @click="reset">新建对话</el-button>
          </div>
        </template>
        <div ref="chat" class="conversation" role="log" aria-label="对话记录" aria-live="polite">
          <div class="bubble assistant">选择一项能力并发送测试消息。团购需求分析支持继续补充套数和预算。</div>
          <div v-for="(entry, index) in entries" :key="index" class="bubble" :class="entry.kind">
            <div class="bubble-label">{{ entry.label }}</div>
            {{ entry.text }}
          </div>
          <div v-if="phase === 'running'" class="bubble assistant" role="status">正在等待测试结果…</div>
        </div>
        <form class="composer" @submit.prevent="submit">
          <div class="samples" aria-label="测试样例">
            <el-button v-for="item in samples" :key="item.capability" native-type="button"
              :aria-pressed="capability === item.capability" :disabled="phase === 'running'"
              :type="capability === item.capability ? 'primary' : 'default'" plain @click="choose(item.capability)">
              {{ item.action }}
            </el-button>
          </div>
          <label for="dialogue-input">测试消息</label>
          <el-input id="dialogue-input" ref="inputControl" v-model="input" type="textarea" :rows="3" maxlength="1000"
            show-word-limit :disabled="phase === 'running'" placeholder="例如：客户要 100 套冬季工装，每套预算 300 元。"
            @keydown.ctrl.enter.prevent="submit" />
          <div class="panel-header actions">
            <span>当前能力：{{ selected.label }}</span>
            <div>
              <el-button v-if="phase === 'failed' && latestRequest" native-type="button" @click="retry">重试上一条</el-button>
              <el-button type="primary" native-type="submit" :loading="phase === 'running'" :disabled="!input.trim()">发送测试</el-button>
            </div>
          </div>
        </form>
      </el-card>
      <el-card shadow="never" class="status-panel">
        <template #header><h2>联动状态</h2></template>
        <ol aria-live="polite">
          <li v-for="step in steps" :key="step.label">
            <span>{{ step.label }}</span><el-tag :type="step.type" effect="light">{{ step.status }}</el-tag>
          </li>
        </ol>
        <el-divider />
        <h2>最近一次结果</h2>
        <p v-if="phase === 'idle'" class="muted">发送测试后，这里会显示最近一次结果。</p>
        <p v-else-if="phase === 'running'" class="muted">等待后端返回。</p>
        <p v-else-if="phase === 'failed'" class="error-detail" role="alert">{{ errorText }}</p>
        <template v-else-if="response">
          <p class="muted">{{ response.mode === 'demo' ? '本机演示 · 待人工确认' : '待人工确认' }}</p>
          <p class="result-text">{{ resultText }}</p>
          <details><summary>查看返回详情</summary><pre>{{ JSON.stringify(response.result, null, 2) }}</pre></details>
        </template>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { FashionApiError } from '@/api/fashion/client'
import { runDialogueTest, type DialogueCapability, type DialogueTestRequest, type DialogueTestResult } from '@/api/fashion/aiDialogue'

const samples = [
  { capability: 'requirement', label: '团购需求分析', action: '试团购需求', text: '客户要 100 套冬季工装，每套预算 300 元。' },
  { capability: 'product', label: '商品属性建议', action: '试商品属性', text: '给示例商品 DEMO-JACKET 的冬季加绒工装外套补充属性。' },
  { capability: 'styling', label: '选品搭配建议', action: '试选品搭配', text: '给 100 套冬季工装搭配外套和长裤，每套预算 300 元。' }
] as const

type Phase = 'idle' | 'running' | 'done' | 'failed'
type Entry = { kind: 'user' | 'assistant' | 'failure'; label: string; text: string }
const FOLLOW_UP_LIMIT = 6
const capability = ref<DialogueCapability>('requirement')
const input = ref('')
const chat = ref<HTMLElement>()
const inputControl = ref<{ focus: () => void }>()
const entries = ref<Entry[]>([])
const completedMessages: string[] = []
const response = shallowRef<DialogueTestResult>()
const latestRequest = shallowRef<DialogueTestRequest>()
const resultText = ref('')
const errorText = ref('')
const pythonFailed = ref(false)
const phase = ref<Phase>('idle')
let pending: AbortController | undefined
const selected = computed(() => samples.find(sample => sample.capability === capability.value) ?? samples[0])

const steps = computed(() => {
  const label = ['Java 接收任务', 'Python 处理任务', '网页收到结果']
  const status = {
    idle: ['待发送', '待发送', '待发送'],
    running: ['请求已发出', '等待确认', '等待返回'],
    done: ['已接收', '处理完成', '已返回'],
    failed: [pythonFailed.value ? '已接收' : '请求未完成', pythonFailed.value ? '处理失败' : '未确认完成', '已显示错误']
  }[phase.value]
  const type = phase.value === 'done' ? 'success' : phase.value === 'failed' ? 'danger' : 'info'
  return label.map((text, index) => ({ label: text, status: status[index], type } as const))
})

watch(() => entries.value.length, async () => {
  await nextTick()
  if (chat.value) chat.value.scrollTop = chat.value.scrollHeight
})

function choose(value: DialogueCapability) {
  capability.value = value
  input.value = selected.value.text
  nextTick(() => inputControl.value?.focus())
}

function reset() {
  pending?.abort()
  pending = undefined
  capability.value = 'requirement'
  input.value = ''
  entries.value = []
  completedMessages.length = 0
  latestRequest.value = undefined
  response.value = undefined
  resultText.value = ''
  errorText.value = ''
  pythonFailed.value = false
  phase.value = 'idle'
}

function submit() {
  const message = input.value.trim()
  if (!message || phase.value === 'running') return
  const context = capability.value === 'requirement' ? completedMessages.slice(-FOLLOW_UP_LIMIT) : []
  input.value = ''
  void send({ capability: capability.value, message, context })
}

function retry() {
  if (latestRequest.value && phase.value === 'failed') void send(latestRequest.value, true)
}

async function send(request: DialogueTestRequest, retried = false) {
  const operation = new AbortController()
  pending = operation
  latestRequest.value = request
  phase.value = 'running'
  response.value = undefined
  errorText.value = ''
  pythonFailed.value = false
  const label = samples.find(sample => sample.capability === request.capability)?.label ?? '测试'
  entries.value.push({ kind: 'user', label: retried ? `重试 · ${label}` : label, text: request.message })
  try {
    const { data } = await runDialogueTest(request, operation.signal)
    if (pending !== operation) return
    if (!data?.result || typeof data.result !== 'object') throw new Error('服务返回的数据缺少测试结果。')
    response.value = data
    resultText.value = summarize(request.capability, data.result)
    entries.value.push({ kind: 'assistant', label: label + ' · 待确认', text: resultText.value })
    if (request.capability === 'requirement') {
      completedMessages.push(request.message)
      if (completedMessages.length > FOLLOW_UP_LIMIT) completedMessages.shift()
    }
    phase.value = 'done'
  } catch (error) {
    if (pending !== operation) return
    const detail = error instanceof Error ? error.message : '测试未完成，请稍后重试。'
    pythonFailed.value = error instanceof FashionApiError && error.businessData?.stage === 'python'
    const reference = error instanceof FashionApiError && error.correlationId ? `\n查询编号：${error.correlationId}` : ''
    errorText.value = detail + reference
    entries.value.push({ kind: 'failure', label: '测试失败', text: errorText.value })
    phase.value = 'failed'
  } finally {
    if (pending === operation) pending = undefined
  }
}

onBeforeUnmount(() => { pending?.abort(); pending = undefined })

function record(value: unknown): Record<string, unknown> {
  return value && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : {}
}

function list(value: unknown): unknown[] { return Array.isArray(value) ? value : [] }

function show(value: unknown): string {
  if (typeof value === 'number' || typeof value === 'string') return String(value)
  return ''
}

function amount(value: unknown, currency = 'CNY') {
  return typeof value === 'number' ? new Intl.NumberFormat('zh-CN', { style: 'currency', currency }).format(value / 100) : ''
}

function summarize(kind: DialogueCapability, result: Record<string, unknown>) {
  const draft = record(result.draft)
  if (kind === 'requirement') {
    const budgetBasis: Record<string, string> = { total: '整单预算', per_set: '每套预算', per_item: '单品预算' }
    const budgetLines = list(draft.budget_constraints).map(value => {
      const item = record(value)
      const currency = /^[A-Z]{3}$/.test(show(item.currency)) ? show(item.currency) : 'CNY'
      const minimum = amount(item.minimum_minor, currency)
      const maximum = amount(item.maximum_minor, currency)
      return maximum ? `${budgetBasis[show(item.basis)] || '预算'}：${minimum && minimum !== maximum ? `${minimum}–` : ''}${maximum}` : ''
    })
    return [
      `团购套数：${show(draft.set_count) || '待确认'}${show(draft.set_count) ? ' 套' : ''}`,
      ...budgetLines,
      `季节：${show(draft.season) || '待确认'}`,
      ...list(result.unresolved_questions).map(value => `待确认：${show(value)}`)
    ].filter(Boolean).join('\n')
  }
  if (kind === 'product') {
    const labels: Record<string, string> = { product_ref: '商品', category_code: '品类', color_name: '颜色', season: '季节', style: '风格', scene: '场景', audience: '适用人群' }
    const tags = list(draft.observable_tags).map(show).filter(Boolean)
    return [
      ...Object.entries(labels).filter(([field]) => show(draft[field])).map(([field, label]) => `${label}：${show(draft[field])}`),
      ...(tags.length ? [`标签：${tags.join('、')}`] : []),
      ...list(result.ambiguities).map(value => `待确认：${show(value)}`)
    ].join('\n') || '商品属性建议已返回，可查看返回详情。'
  }
  return list(result.tiers).flatMap(value => {
    const tier = record(value)
    return [
      ...list(tier.combinations).map(value => {
        const combo = record(value)
        const price = amount(combo.conservative_unit_price_minor)
        const items = list(combo.items).map(value => {
          const item = record(value)
          return show(item.product_name) || show(item.candidate_ref)
        }).filter(Boolean)
        return `${show(tier.category_count)} 品类 · ${show(combo.name)}${price ? ` · 参考单价 ${price}` : ''}${items.length ? `\n${items.join(' + ')}` : ''}`
      }),
      ...list(tier.shortage_reasons).map(value => `候选不足：${show(value)}`)
    ]
  }).join('\n') || '选品结果已返回，可查看返回详情。'
}
</script>

<style scoped>
.ai-dialogue { background: #f5f7fa; min-height: calc(100vh - 85px); }
.page-heading { margin-bottom: 18px; }
h1, h2, p { margin: 0; }
h1 { font-size: 26px; font-weight: 650; margin-bottom: 5px; color: #18304c; }
h2 { font-size: 16px; font-weight: 650; }
.page-heading p, .muted, .actions > span { color: #53657a; }
.workspace { display: grid; grid-template-columns: minmax(0, 1fr) minmax(285px, 34%); gap: 16px; align-items: start; }
.workspace :deep(.el-card) { min-width: 0; }
.panel-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px; }
.conversation { display: flex; flex-direction: column; gap: 12px; min-height: 250px; height: 39vh; overflow: auto; padding: 2px 2px 15px; }
.bubble { align-self: flex-start; max-width: 90%; color: #22344e; background: #eef3fa; border-radius: 12px 12px 12px 4px; padding: 9px 13px; line-height: 1.6; white-space: pre-wrap; overflow-wrap: anywhere; }
.bubble-label { font-weight: 650; font-size: 13px; }
.user { align-self: flex-end; background: #e0ecff; border-radius: 12px 12px 4px 12px; }
.failure, .error-detail { color: #90291e; background: #fff1ed; }
.composer { border-top: 1px solid #e6eaf0; padding-top: 13px; }
.samples { display: flex; gap: 8px; flex-wrap: wrap; }
.samples :deep(.el-button + .el-button) { margin-left: 0; }
.composer label { display: block; margin: 10px 0 5px; }
.actions { margin-top: 10px; }
.status-panel ol { list-style: none; padding: 0; margin: 0; }
.status-panel li { display: flex; justify-content: space-between; align-items: center; gap: 8px; padding: 5px 0; }
.status-panel p { margin-top: 8px; }
.result-text, .error-detail, pre { padding: 10px; border-radius: 6px; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.6; }
.result-text, pre { background: #f0f5fc; }
details { margin-top: 8px; }
summary { cursor: pointer; color: #2155a3; }
@media (max-width: 850px) { .workspace { grid-template-columns: 1fr; } }
</style>
