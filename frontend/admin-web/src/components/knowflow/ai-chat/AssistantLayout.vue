<template>
  <div
    class="assistant-layout"
    :class="{
      'session-collapsed': sessionCollapsed,
      'chat-collapsed': chatCollapsed,
      'no-business': !hasBusinessPanel
    }"
    :style="layoutStyle"
  >
    <!-- 左侧：会话列表 -->
    <SessionList
      :sessions="sessions"
      :active-session-id="activeSessionId"
      :loading="sessionLoading"
      :collapsed="sessionCollapsed"
      :assistant-name="assistantName"
      @select="$emit('session-select', $event)"
      @create="$emit('session-create')"
      @rename="(id, title) => $emit('session-rename', id, title)"
      @delete="$emit('session-delete', $event)"
      @toggle-collapse="sessionCollapsed = !sessionCollapsed"
    />

    <!-- 分隔线 -->
    <div
      class="resize-handle"
      role="separator"
      aria-orientation="vertical"
      @mousedown="startResize('session', $event)"
    />

    <!-- 中间：业务面板（可选） -->
    <main class="workbench">
      <slot name="business" />
    </main>

    <!-- 分隔线 -->
    <div
      class="resize-handle"
      role="separator"
      aria-orientation="vertical"
      @mousedown="startResize('chat', $event)"
    />

    <!-- 右侧：聊天面板 -->
    <ChatPanel
      ref="chatPanelRef"
      :messages="messages"
      :is-loading="chatLoading"
      :collapsed="chatCollapsed"
      :assistant-name="assistantName"
      :placeholder="chatPlaceholder"
      :quick-commands="quickCommands"
      @send="$emit('chat-send', $event)"
      @quick-command="$emit('quick-command', $event)"
      @toggle-collapse="chatCollapsed = !chatCollapsed"
    >
      <template #message-extra="slotProps">
        <slot name="message-extra" v-bind="slotProps" />
      </template>
    </ChatPanel>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import SessionList from '@/components/knowflow/ai-chat/SessionList.vue'
import ChatPanel from '@/components/knowflow/ai-chat/ChatPanel.vue'

const props = defineProps({
  sessions: { type: Array, default: () => [] },
  activeSessionId: { type: [Number, String], default: null },
  sessionLoading: { type: Boolean, default: false },
  messages: { type: Array, default: () => [] },
  chatLoading: { type: Boolean, default: false },
  assistantName: { type: String, default: 'AI 助手' },
  chatPlaceholder: { type: String, default: '输入消息...' },
  quickCommands: { type: Array, default: () => [] },
  hasBusinessPanel: { type: Boolean, default: true }
})

defineEmits([
  'session-select',
  'session-create',
  'session-rename',
  'session-delete',
  'chat-send',
  'quick-command'
])

const sessionCollapsed = ref(false)
const chatCollapsed = ref(false)
const sessionColumnWidth = ref(280)
const chatColumnWidth = ref(392)
const chatPanelRef = ref(null)

const layoutStyle = computed(() => ({
  '--session-column-width': `${sessionColumnWidth.value}px`,
  '--chat-column-width': `${chatColumnWidth.value}px`
}))

function startResize(column, event) {
  const startX = event.clientX
  const isSession = column === 'session'
  const startWidth = isSession ? sessionColumnWidth.value : chatColumnWidth.value

  function onMouseMove(e) {
    const diff = e.clientX - startX
    if (isSession) {
      sessionColumnWidth.value = Math.max(180, Math.min(400, startWidth + diff))
    } else {
      chatColumnWidth.value = Math.max(280, Math.min(600, startWidth - diff))
    }
  }

  function onMouseUp() {
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }

  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
}
</script>

<style scoped>
.assistant-layout {
  display: grid;
  grid-template-columns: var(--session-column-width) 4px minmax(400px, 1fr) 4px var(--chat-column-width);
  height: 100%;
  overflow: hidden;
}

.assistant-layout.session-collapsed {
  grid-template-columns: 48px 4px minmax(400px, 1fr) 4px var(--chat-column-width);
}

.assistant-layout.chat-collapsed {
  grid-template-columns: var(--session-column-width) 4px minmax(400px, 1fr) 4px 48px;
}

.assistant-layout.session-collapsed.chat-collapsed {
  grid-template-columns: 48px 4px minmax(400px, 1fr) 4px 48px;
}

.resize-handle {
  width: 4px;
  cursor: col-resize;
  background: transparent;
  transition: background 0.15s;
}

.resize-handle:hover {
  background: #409eff;
}

.workbench {
  overflow-y: auto;
  background: #fff;
}
</style>
