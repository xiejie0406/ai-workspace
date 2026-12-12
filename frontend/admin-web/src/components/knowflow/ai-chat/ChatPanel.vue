<template>
  <aside
    class="chat-column"
    :class="{ 'is-dragging': isDragging }"
    @dragenter.prevent="handleDragEnter"
    @dragover.prevent="handleDragOver"
    @dragleave.prevent="handleDragLeave"
    @drop.prevent="handleDrop"
  >
    <input
      ref="fileInputRef"
      class="chat-file-input"
      type="file"
      :accept="uploadAccept"
      :multiple="multiple"
      @change="handleFileInputChange"
    />

    <div class="column-header">
      <div v-if="!collapsed" class="header-main">
        <strong>AI 对话框</strong>
        <span>{{ assistantName }}</span>
      </div>
      <el-button :icon="collapsed ? ArrowLeft : ArrowRight" text @click="$emit('toggle-collapse')" />
    </div>

    <template v-if="!collapsed">
      <section v-if="uploadEnabled" class="upload-strip">
        <button
          class="upload-strip-button"
          type="button"
          :disabled="uploadLoading"
          @click="openFilePicker"
        >
          <span class="upload-strip-icon">
            <el-icon v-if="uploadLoading" class="is-loading"><Loading /></el-icon>
            <el-icon v-else><Upload /></el-icon>
          </span>
          <span>
            <strong>{{ uploadLabel }}</strong>
            <small>{{ uploadHint }}</small>
          </span>
        </button>
      </section>

      <div class="chat-messages" ref="messagesContainer">
        <div v-if="messages.length === 0" class="chat-empty">
          <p>开始与 {{ assistantName }} 对话</p>
          <small>上传资料、补充规则，或直接输入问题</small>
        </div>

        <article
          v-for="message in messages"
          :key="message.id"
          class="chat-message"
          :class="message.role"
        >
          <div class="avatar">{{ message.role === 'user' ? '我' : 'AI' }}</div>
          <div class="bubble">
            <strong>{{ message.role === 'user' ? '用户' : assistantName }}</strong>
            <div class="message-content" v-html="renderContent(message.content)"></div>
            <slot name="message-extra" :message="message" />
          </div>
        </article>

        <div v-if="isLoading" class="chat-message assistant">
          <div class="avatar">AI</div>
          <div class="bubble">
            <strong>{{ assistantName }}</strong>
            <p><el-icon class="is-loading"><Loading /></el-icon> 思考中...</p>
          </div>
        </div>
      </div>

      <div v-if="quickCommands?.length" class="quick-actions">
        <button
          class="quick-actions-toggle"
          type="button"
          @click="quickCommandsOpen = !quickCommandsOpen"
        >
          <span>常用指令</span>
          <el-icon :class="{ collapsed: !quickCommandsOpen }"><ArrowDown /></el-icon>
        </button>
        <div v-show="quickCommandsOpen" class="quick-action-tags">
          <button v-for="cmd in quickCommands" :key="cmd" @click="$emit('quick-command', cmd)">
            {{ cmd }}
          </button>
        </div>
      </div>

      <div class="composer">
        <div class="composer-input-wrapper">
          <div v-if="uploadFiles.length" class="file-chip-list">
            <span
              v-for="file in uploadFiles"
              :key="file.id"
              class="file-chip"
              :class="file.status"
              :title="file.message || file.name"
            >
              <span class="file-name">{{ file.name }}</span>
              <small>{{ formatFileSize(file.size) }}</small>
              <el-icon v-if="file.status === 'uploading'" class="is-loading"><Loading /></el-icon>
              <button
                v-else
                type="button"
                title="移除"
                @click="$emit('remove-upload-file', file.id)"
              >
                <el-icon><Close /></el-icon>
              </button>
            </span>
          </div>

          <el-input
            v-model="draft"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            :placeholder="placeholder"
            resize="none"
            class="ai-chat-input"
            @keydown.enter.exact.prevent="handleSend"
          />
          <div class="composer-actions">
            <el-button
              v-if="uploadEnabled"
              :icon="Upload"
              circle
              title="上传文件"
              :loading="uploadLoading"
              @click="openFilePicker"
            />
            <el-button type="primary" :icon="Promotion" circle title="发送" @click="handleSend" />
          </div>
        </div>
      </div>
    </template>

    <div v-if="!collapsed && isDragging && uploadEnabled" class="drop-overlay">
      <div class="drop-card">
        <el-icon><Upload /></el-icon>
        <strong>松开后上传到 {{ assistantName }}</strong>
        <span>{{ uploadHint }}</span>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { renderMarkdown } from '@/components/knowflow/markdown'
import { ref, nextTick, watch } from 'vue'
import { ArrowDown, ArrowLeft, ArrowRight, Close, Loading, Promotion, Upload } from '@element-plus/icons-vue'

const props = defineProps({
  messages: { type: Array, default: () => [] },
  isLoading: { type: Boolean, default: false },
  collapsed: { type: Boolean, default: false },
  assistantName: { type: String, default: 'AI 助手' },
  placeholder: { type: String, default: '输入消息...' },
  quickCommands: { type: Array, default: () => [] },
  uploadEnabled: { type: Boolean, default: true },
  uploadLabel: { type: String, default: '上传文件' },
  uploadHint: { type: String, default: '支持 Excel / PDF / 图片，10MB 以内' },
  uploadAccept: { type: String, default: '' },
  uploadLoading: { type: Boolean, default: false },
  uploadFiles: { type: Array, default: () => [] },
  multiple: { type: Boolean, default: true }
})

const emit = defineEmits(['send', 'quick-command', 'toggle-collapse', 'upload', 'remove-upload-file'])

const draft = ref('')
const quickCommandsOpen = ref(false)
const messagesContainer = ref(null)
const fileInputRef = ref(null)
const isDragging = ref(false)
let dragDepth = 0

function handleSend() {
  const text = draft.value.trim()
  if (!text || props.isLoading) return
  emit('send', text)
  draft.value = ''
}

function openFilePicker() {
  if (!props.uploadEnabled || props.uploadLoading) return
  fileInputRef.value?.click()
}

function handleFileInputChange(event) {
  const files = Array.from(event.target.files || [])
  if (files.length) emit('upload', files)
  event.target.value = ''
}

function handleDragEnter(event) {
  if (!props.uploadEnabled || !hasFiles(event)) return
  dragDepth += 1
  isDragging.value = true
}

function handleDragOver(event) {
  if (!props.uploadEnabled || !hasFiles(event)) return
  event.dataTransfer.dropEffect = 'copy'
  isDragging.value = true
}

function handleDragLeave() {
  dragDepth = Math.max(0, dragDepth - 1)
  if (dragDepth === 0) isDragging.value = false
}

function handleDrop(event) {
  dragDepth = 0
  isDragging.value = false
  if (!props.uploadEnabled || !hasFiles(event)) return
  const files = Array.from(event.dataTransfer.files || [])
  if (files.length) emit('upload', files)
}

function hasFiles(event) {
  return Array.from(event.dataTransfer?.types || []).includes('Files')
}

function renderContent(content) {
  if (!content) return ''
  return renderMarkdown(String(content))
}

function formatFileSize(size) {
  if (!size) return ''
  if (size < 1024) return `${size}B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)}KB`
  return `${(size / 1024 / 1024).toFixed(1)}MB`
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

watch(() => props.messages.length, () => {
  scrollToBottom()
})

watch(() => props.isLoading, (val) => {
  if (val) scrollToBottom()
})

defineExpose({ scrollToBottom, openFilePicker })
</script>

<style scoped>
.chat-column {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  background: #f8fafc;
  border-left: 1px solid #dbe4ef;
}

.chat-file-input {
  display: none;
}

.column-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 64px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #e2e8f0;
}

.header-main {
  min-width: 0;
}

.column-header strong {
  display: block;
  color: #0f172a;
  font-size: 15px;
  line-height: 22px;
}

.column-header span {
  display: block;
  margin-top: 2px;
  overflow: hidden;
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.upload-strip {
  padding: 10px 12px 0;
  background: #fff;
}

.upload-strip-button {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  gap: 10px;
  width: 100%;
  padding: 10px;
  text-align: left;
  background: #f8fbff;
  border: 1px solid #cfe0f5;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;
}

.upload-strip-button:hover:not(:disabled) {
  background: #f1f7ff;
  border-color: #8ec5ff;
  box-shadow: 0 8px 20px rgba(30, 98, 176, 0.08);
}

.upload-strip-button:disabled {
  cursor: not-allowed;
  opacity: 0.72;
}

.upload-strip-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  color: #1677ff;
  background: #e8f3ff;
  border-radius: 8px;
}

.upload-strip-button strong {
  display: block;
  color: #0f172a;
  font-size: 13px;
  line-height: 18px;
}

.upload-strip-button small {
  display: block;
  margin-top: 2px;
  overflow: hidden;
  color: #64748b;
  font-size: 12px;
  line-height: 17px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px 14px 10px;
}

.chat-empty {
  padding: 64px 20px;
  color: #94a3b8;
  text-align: center;
}

.chat-empty p {
  margin: 0 0 4px;
  color: #64748b;
  font-size: 14px;
}

.chat-empty small {
  font-size: 12px;
}

.chat-message {
  display: flex;
  gap: 9px;
  margin-bottom: 14px;
}

.chat-message.user {
  flex-direction: row-reverse;
}

.avatar {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  color: #1677ff;
  font-size: 12px;
  font-weight: 700;
  background: #e8f3ff;
  border-radius: 50%;
}

.chat-message.user .avatar {
  color: #047857;
  background: #dff7eb;
}

.bubble {
  max-width: min(82%, 320px);
  padding: 10px 12px;
  color: #1e293b;
  background: #fff;
  border: 1px solid #e7edf4;
  border-radius: 8px;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.04);
}

.chat-message.user .bubble {
  color: #fff;
  background: #1677ff;
  border-color: #1677ff;
}

.bubble strong {
  display: block;
  margin-bottom: 4px;
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
}

.chat-message.user .bubble strong {
  color: rgba(255, 255, 255, 0.78);
}

.message-content {
  color: inherit;
  font-size: 13px;
  line-height: 1.65;
  word-break: break-word;
}

.quick-actions {
  padding: 8px 14px;
  background: #fff;
  border-top: 1px solid #e2e8f0;
}

.quick-actions-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 0;
  color: #64748b;
  font-size: 12px;
  line-height: 20px;
  background: none;
  border: 0;
  cursor: pointer;
}

.quick-actions-toggle .el-icon {
  transition: transform 0.16s ease;
}

.quick-actions-toggle .el-icon.collapsed {
  transform: rotate(-90deg);
}

.quick-action-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.quick-action-tags button {
  min-height: 26px;
  padding: 3px 10px;
  color: #475569;
  font-size: 12px;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.15s ease;
}

.quick-action-tags button:hover {
  color: #1677ff;
  background: #eef6ff;
  border-color: #b7d8ff;
}

.composer {
  padding: 10px 14px 14px;
  background: #fff;
  border-top: 1px solid #e2e8f0;
}

.composer-input-wrapper {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 9px;
  background: #f8fafc;
  border: 1px solid #dbe4ef;
  border-radius: 8px;
  transition: border-color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;
}

.composer-input-wrapper:focus-within {
  background: #fff;
  border-color: #1677ff;
  box-shadow: 0 0 0 3px rgba(22, 119, 255, 0.1);
}

.file-chip-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.file-chip {
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  min-height: 28px;
  gap: 6px;
  padding: 3px 7px;
  color: #475569;
  font-size: 12px;
  background: #fff;
  border: 1px solid #dbe4ef;
  border-radius: 8px;
}

.file-chip.uploading {
  color: #1d4ed8;
  border-color: #bfdbfe;
  background: #eff6ff;
}

.file-chip.done {
  color: #047857;
  border-color: #bbf7d0;
  background: #f0fdf4;
}

.file-chip.error,
.file-chip.blocked {
  color: #b42318;
  border-color: #fecaca;
  background: #fff7f7;
}

.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-chip small {
  flex-shrink: 0;
  color: inherit;
  opacity: 0.72;
}

.file-chip button {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  padding: 0;
  color: inherit;
  background: transparent;
  border: 0;
  border-radius: 50%;
  cursor: pointer;
}

:deep(.ai-chat-input .el-textarea__inner) {
  padding: 0 2px;
  color: #0f172a;
  background: transparent;
  border: 0;
  box-shadow: none;
}

:deep(.ai-chat-input .el-textarea__inner:focus) {
  box-shadow: none;
}

.composer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.drop-overlay {
  position: absolute;
  inset: 64px 10px 10px;
  z-index: 8;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(248, 250, 252, 0.86);
  border: 1px dashed #1677ff;
  border-radius: 10px;
  backdrop-filter: blur(2px);
}

.drop-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  width: min(260px, calc(100% - 32px));
  padding: 24px 18px;
  color: #0f172a;
  text-align: center;
  background: #fff;
  border: 1px solid #dbeafe;
  border-radius: 8px;
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.14);
}

.drop-card .el-icon {
  color: #1677ff;
  font-size: 28px;
}

.drop-card span {
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
}
</style>
