<template>
  <div class="chat-page">
    <aside class="session-panel">
      <div class="session-header">
        <strong>会话</strong>
        <el-button :icon="Plus" size="small" text title="新建会话" @click="startNewSession" />
      </div>

      <el-select v-model="selectedKb" class="kb-select" placeholder="选择知识库" @change="handleKbChange">
        <el-option
          v-for="kb in knowledgeBases"
          :key="kb.id"
          :label="kb.name"
          :value="kb.id"
        />
      </el-select>

      <div class="session-list">
        <button
          v-for="session in chatSessions"
          :key="session.id"
          class="session-item"
          :class="{ active: session.id === activeSession }"
          @click="selectSession(session.id)"
        >
          <span>{{ session.title }}</span>
          <small>{{ session.time }}</small>
        </button>
        <div v-if="!chatSessions.length" class="empty-sessions">
          还没有真实会话，发送第一个问题后自动创建。
        </div>
      </div>
    </aside>
    <div class="resizer" :class="{ dragging: isResizing === 'left' }" @mousedown="startResizeLeft"></div>

    <section class="conversation-panel">
      <div class="conversation-header">
        <div>
          <h1>AI 知识库问答</h1>
          <p>基于企业文档回答，答案必须带引用来源。</p>
        </div>
        <div class="conversation-actions">
          <el-tag type="success" effect="light">RAG 已开启</el-tag>
          <el-button :icon="Download" disabled>导出 PDF</el-button>
        </div>
      </div>

      <div ref="messageListRef" class="message-list">
        <section v-if="!messages.length && !isGenerating" class="empty-chat">
          <strong>向企业知识库提问</strong>
          <span>当前不会加载模拟消息。发送问题后，系统会调用后端 RAG 接口，基于已入库文档返回答案和引用。</span>
          <div class="empty-prompts">
            <button @click="draft = '这份知识库里有哪些报销审批要求？'">报销审批要求</button>
            <button @click="draft = '超过 5000 元的报销怎么处理？'">大额报销流程</button>
            <button @click="draft = '普通报销多久完成初审？'">初审时限</button>
          </div>
        </section>

        <article
          v-for="message in messages"
          :key="message.id"
          class="message"
          :class="`message--${message.role}`"
        >
          <div class="message-avatar">{{ message.role === 'user' ? '我' : 'AI' }}</div>
          <div class="message-body">
            <div class="message-meta">
              <strong>{{ message.role === 'user' ? '员工提问' : 'KnowFlow Agent' }}</strong>
              <span>{{ message.time }}</span>
            </div>
            <div class="message-content">
              <p v-for="line in splitMessage(message.content)" :key="line">{{ line }}</p>
            </div>
            <div v-if="message.citations?.length" class="message-citations">
              <button
                v-for="id in message.citations"
                :key="id"
                class="citation-chip"
                @click="selectCitation(id)"
              >
                引用 {{ id }}
              </button>
            </div>
            <div v-if="message.role === 'assistant'" class="message-tools">
              <el-button size="small" :icon="Check" plain>有用</el-button>
              <el-button size="small" :icon="Close" plain @click="feedbackVisible = true">无用</el-button>
              <el-button size="small" :icon="CopyDocument" plain @click="copyAnswer(message.content)">复制</el-button>
              <el-button size="small" :icon="DocumentChecked" plain @click="sopVisible = true">生成 SOP</el-button>
            </div>
          </div>
        </article>

        <article v-if="isGenerating" class="message message--assistant">
          <div class="message-avatar">AI</div>
          <div class="message-body">
            <div class="message-meta">
              <strong>KnowFlow Agent</strong>
              <span>生成中</span>
            </div>
            <div class="retrieval-steps">
              <div
                v-for="step in retrievalSteps"
                :key="step.name"
                class="retrieval-step"
                :class="{ active: step.active }"
              >
                <el-icon v-if="step.active" class="is-loading"><Loading /></el-icon>
                <span v-else>{{ step.done ? '✓' : '○' }}</span>
                <strong>{{ step.name }}</strong>
                <small>{{ step.text }}</small>
              </div>
            </div>
          </div>
        </article>
      </div>

      <div class="composer">
        <div class="quick-prompts">
          <button @click="draft = '这份知识库里有哪些报销审批要求？'">报销审批要求</button>
          <button @click="draft = '超过 5000 元的报销怎么处理？'">大额报销流程</button>
          <button @click="draft = '普通报销多久完成初审？'">初审时限</button>
        </div>
        <div class="composer-input">
          <el-input
            v-model="draft"
            type="textarea"
            :autosize="{ minRows: 2, maxRows: 3 }"
            placeholder="输入问题，例如：超过 5000 元的报销怎么处理？"
            @keydown.enter.exact.prevent="sendQuestion"
          />
          <el-button type="primary" :icon="Promotion" :loading="isGenerating" @click="sendQuestion">
            发送
          </el-button>
        </div>
      </div>
    </section>
    <div class="resizer resizer-right" :class="{ dragging: isResizing === 'right' }" @mousedown="startResizeRight"></div>

    <KfCitationPanel
      :style="{ width: rightWidth + 'px' }"
      :citations="citations"
      :active-id="activeCitation"
      @select="selectCitation"
    />

    <el-drawer v-model="citationDrawerVisible" title="引用来源" size="420px">
      <KfCitationPanel
        :citations="citations"
        :active-id="activeCitation"
        @select="selectCitation"
      />
    </el-drawer>

    <el-dialog v-model="feedbackVisible" title="这条回答哪里不准确？" width="420px">
      <el-checkbox-group v-model="feedbackReasons" class="feedback-group">
        <el-checkbox label="答案不准确" />
        <el-checkbox label="没有引用来源" />
        <el-checkbox label="引用不相关" />
        <el-checkbox label="回答不完整" />
        <el-checkbox label="权限范围不对" />
      </el-checkbox-group>
      <el-input type="textarea" :rows="3" placeholder="补充说明，可选" />
      <template #footer>
        <el-button @click="feedbackVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFeedback">提交反馈</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="sopVisible" title="从回答生成 SOP" width="560px">
      <div class="sop-dialog">
        <p>后续会把当前回答、引用分段和知识库上下文提交到 SOP 服务。当前先保留入口，不写入模拟 SOP。</p>
      </div>
      <template #footer>
        <el-button @click="sopVisible = false">取消</el-button>
        <el-button type="primary" disabled>生成 SOP 草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Check,
  Close,
  CopyDocument,
  DocumentChecked,
  Download,
  Loading,
  Plus,
  Promotion
} from '@element-plus/icons-vue'
import KfCitationPanel from '@/components/knowflow/business/KfCitationPanel.vue'
import {
  askKnowledgeBase,
  getChatMessages,
  getChatSessions,
  getCitations,
  getKnowledgeBases
} from '@/api/knowflow/knowflow.js'

const route = useRoute()
const selectedKb = ref('product')
const activeSession = ref(null)
const knowledgeBases = ref([])
const chatSessions = ref([])
const citations = ref([])
const messages = ref([])
const draft = ref('')
const isGenerating = ref(false)
const activeCitation = ref(null)
const citationDrawerVisible = ref(false)
const feedbackVisible = ref(false)
const sopVisible = ref(false)
const feedbackReasons = ref([])
const messageListRef = ref(null)
const retrievalSteps = ref([])

const leftWidth = ref(260)
const rightWidth = ref(320)
const isResizing = ref(null)

const startResizeLeft = e => {
  isResizing.value = 'left'
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const startX = e.clientX
  const startW = leftWidth.value
  const onMove = ev => {
    leftWidth.value = Math.max(180, Math.min(400, startW + ev.clientX - startX))
  }
  const onUp = () => {
    isResizing.value = null
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}

const startResizeRight = e => {
  isResizing.value = 'right'
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const startX = e.clientX
  const startW = rightWidth.value
  const onMove = ev => {
    rightWidth.value = Math.max(200, Math.min(480, startW - ev.clientX + startX))
  }
  const onUp = () => {
    isResizing.value = null
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}

const buildRetrievalSteps = (stage = 'retrieving', retrievedCount = 0, citationCount = 0) => {
  if (stage === 'done') {
    return [
      { name: '检索知识库', text: `召回 ${retrievedCount} 个分段`, done: true, active: false },
      { name: '生成回答', text: '已完成', done: true, active: false },
      { name: '引用校验', text: `采用 ${citationCount} 条引用`, done: true, active: false }
    ]
  }
  return [
    { name: '检索知识库', text: '正在按知识库过滤检索', done: false, active: true },
    { name: '生成回答', text: '等待检索结果', done: false, active: false },
    { name: '引用校验', text: '等待回答生成', done: false, active: false }
  ]
}

const splitMessage = content => {
  return String(content || '').split('\n').filter(Boolean)
}

const scrollToBottom = async () => {
  await nextTick()
  if (messageListRef.value) {
    messageListRef.value.scrollTop = messageListRef.value.scrollHeight
  }
}

const selectCitation = id => {
  activeCitation.value = id
  if (window.innerWidth < 1180) {
    citationDrawerVisible.value = true
  }
}

const startNewSession = () => {
  activeSession.value = null
  messages.value = []
  citations.value = []
  activeCitation.value = null
}

const loadSessions = async () => {
  chatSessions.value = await getChatSessions({ kbId: selectedKb.value })
}

const selectSession = async sessionId => {
  activeSession.value = sessionId
  const [messageList, citationList] = await Promise.all([
    getChatMessages({ sessionId }),
    getCitations({ sessionId })
  ])
  const citationIds = citationList.map(citation => citation.id)
  const lastAssistantIndex = [...messageList].reverse().findIndex(message => message.role === 'assistant')
  messages.value = messageList.map((message, index) => {
    const isLastAssistant = lastAssistantIndex >= 0 && index === messageList.length - 1 - lastAssistantIndex
    return {
      ...message,
      citations: isLastAssistant ? citationIds : (message.citations || [])
    }
  })
  citations.value = citationList
  activeCitation.value = citationList[0]?.id || null
  await scrollToBottom()
}

const handleKbChange = async () => {
  startNewSession()
  await loadSessions()
}

const sendQuestion = async () => {
  const question = draft.value.trim()
  if (!question || isGenerating.value) return

  messages.value.push({
    id: Date.now(),
    role: 'user',
    content: question,
    time: '刚刚',
    citations: []
  })
  draft.value = ''
  isGenerating.value = true
  retrievalSteps.value = buildRetrievalSteps('retrieving')
  await scrollToBottom()

  try {
    const response = await askKnowledgeBase({
      kbId: selectedKb.value,
      sessionId: activeSession.value,
      question,
      topK: 5
    })
    const citationList = response.citations || []
    const citationIds = citationList.map(citation => citation.id)

    citations.value = citationList
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: response.answer,
      citations: citationIds,
      time: '刚刚'
    })
    activeSession.value = String(response.sessionId)
    activeCitation.value = citationIds[0] || null
    retrievalSteps.value = buildRetrievalSteps('done', response.retrievedCount || 0, citationIds.length)
    await loadSessions()
  } catch (error) {
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: '这次问答请求没有成功，请检查后端服务、模型配置或向量库连接状态。',
      citations: [],
      time: '刚刚'
    })
    ElMessage.error('问答请求失败')
  } finally {
    isGenerating.value = false
    await scrollToBottom()
  }
}

const copyAnswer = async content => {
  await navigator.clipboard.writeText(content)
  ElMessage.success('回答已复制')
}

const submitFeedback = () => {
  feedbackVisible.value = false
  feedbackReasons.value = []
  ElMessage.success('反馈入口已保留，后续会写入问答日志')
}

const loadChatData = async () => {
  try {
    knowledgeBases.value = await getKnowledgeBases()
    if (!knowledgeBases.value.some(kb => kb.id === selectedKb.value)) {
      selectedKb.value = knowledgeBases.value[0]?.id || 'product'
    }
    await loadSessions()
  } catch (error) {
    knowledgeBases.value = []
    chatSessions.value = []
    messages.value = []
    citations.value = []
    ElMessage.error('AI 问答后端数据加载失败')
  }
}

onMounted(async () => {
  if (route.query.kbId) {
    selectedKb.value = route.query.kbId
  }
  if (route.query.q) {
    draft.value = route.query.q
  }
  await loadChatData()
})
</script>

<style scoped>
.chat-page {
  display: flex;
  height: calc(100vh - 112px);
  min-height: 0;
  overflow: hidden;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.session-panel {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  min-width: 0;
  min-height: 0;
  padding: 16px;
  background: #f8fafc;
  border-right: 1px solid #e5e7eb;
}

.resizer {
  width: 4px;
  cursor: col-resize;
  flex-shrink: 0;
  background: transparent;
  transition: background 0.15s ease;
}

.resizer:hover,
.resizer.dragging {
  background: #14b8a6;
}

.session-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  margin-bottom: 12px;
  color: #172033;
}

.kb-select {
  flex-shrink: 0;
  margin-bottom: 14px;
}

.session-list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  min-height: 0;
  overflow-y: auto;
}

.session-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  min-height: 42px;
  padding: 0 12px;
  color: #475569;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.session-item span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-item.active {
  color: #0f766e;
  background: #ecfeff;
  border-color: #14b8a6;
}

.session-item small,
.empty-sessions {
  color: #94a3b8;
  font-size: 12px;
}

.empty-sessions {
  padding: 12px;
  line-height: 1.6;
  background: #fff;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.conversation-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

.conversation-header {
  display: flex;
  flex-shrink: 0;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  min-height: 76px;
  padding: 16px 20px;
  border-bottom: 1px solid #e5e7eb;
}

.conversation-header h1 {
  margin: 0;
  color: #172033;
  font-size: 18px;
}

.conversation-header p {
  margin: 5px 0 0;
  color: #64748b;
  font-size: 13px;
}

.conversation-actions {
  display: flex;
  flex-shrink: 0;
  gap: 8px;
  align-items: center;
}

.message-list {
  flex: 1;
  min-height: 0;
  padding: 18px 20px;
  overflow-y: auto;
  background: #fbfdff;
}

.empty-chat {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 12px;
  min-height: 100%;
  padding: 48px 20px;
  text-align: center;
}

.empty-chat strong {
  color: #172033;
  font-size: 22px;
}

.empty-chat span {
  max-width: 560px;
  color: #64748b;
  line-height: 1.7;
}

.empty-prompts,
.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.empty-prompts {
  justify-content: center;
}

.empty-prompts button,
.quick-prompts button {
  padding: 7px 11px;
  color: #0f766e;
  font-weight: 650;
  background: #ecfeff;
  border: 1px solid #99f6e4;
  border-radius: 999px;
}

.quick-prompts button {
  color: #475569;
  background: #f8fafc;
  border-color: #e5e7eb;
}

.message {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
}

.message-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 34px;
  height: 34px;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  border-radius: 50%;
  background: #0f766e;
}

.message--user .message-avatar {
  background: #2563eb;
}

.message-body {
  max-width: min(780px, 100%);
  padding: 14px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.message--user .message-body {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.message-meta {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
}

.message-meta strong {
  color: #172033;
  font-size: 13px;
}

.message-meta span {
  color: #94a3b8;
  font-size: 12px;
}

.message-content {
  color: #334155;
  font-size: 14px;
  line-height: 1.7;
}

.message-content p {
  margin: 0 0 8px;
  overflow-wrap: anywhere;
}

.message-citations,
.message-tools {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.citation-chip {
  padding: 5px 10px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
  background: #ecfeff;
  border: 1px solid #99f6e4;
  border-radius: 999px;
}

.retrieval-steps {
  display: grid;
  gap: 8px;
  color: #0f766e;
  font-size: 14px;
}

.retrieval-step {
  display: grid;
  grid-template-columns: 22px 90px minmax(0, 1fr);
  gap: 8px;
  align-items: center;
  padding: 8px 10px;
  color: #475569;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.retrieval-step.active {
  color: #0f766e;
  background: #ecfeff;
  border-color: #99f6e4;
}

.retrieval-step strong,
.retrieval-step small {
  display: block;
}

.retrieval-step small {
  color: #64748b;
}

.composer {
  flex-shrink: 0;
  padding: 14px 20px 18px;
  background: #fff;
  border-top: 1px solid #e5e7eb;
}

.quick-prompts {
  margin-bottom: 10px;
}

.composer-input {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 96px;
  gap: 10px;
  align-items: end;
}

.feedback-group {
  display: grid;
  gap: 8px;
  margin-bottom: 14px;
}

.sop-dialog {
  color: #334155;
  line-height: 1.7;
}

@media (max-width: 1180px) {
  .resizer-right {
    display: none;
  }
}

@media (max-width: 760px) {
  .chat-page {
    grid-template-columns: 1fr;
    height: calc(100vh - 96px);
  }

  .session-panel {
    display: none;
  }

  .conversation-header,
  .conversation-actions {
    align-items: flex-start;
    flex-direction: column;
  }

  .composer-input {
    grid-template-columns: 1fr;
  }
}
</style>
