<template>
  <aside class="session-column">
    <div class="column-header">
      <div v-if="!collapsed">
        <strong>会话列表</strong>
        <span>{{ assistantName }}历史任务</span>
      </div>
      <el-button :icon="collapsed ? ArrowRight : ArrowLeft" text @click="$emit('toggle-collapse')" />
    </div>

    <template v-if="!collapsed">
      <el-input
        v-model="keyword"
        class="session-search"
        placeholder="搜索会话"
        clearable
      />
      <el-button
        class="new-session"
        type="primary"
        plain
        :icon="Plus"
        :loading="loading"
        @click="handleCreate"
      >
        新建会话
      </el-button>

      <div class="session-list">
        <div
          v-for="session in filteredSessions"
          :key="session.id"
          class="session-item"
          :class="{ active: session.id === activeSessionId }"
          @click="$emit('select', session.id)"
        >
          <div class="session-item-main">
            <span v-if="renamingId === session.id" class="session-rename">
              <el-input
                v-model="renameValue"
                size="small"
                @blur="confirmRename(session.id)"
                @keydown.enter="confirmRename(session.id)"
                @keydown.escape="cancelRename"
              />
            </span>
            <span v-else class="session-title">{{ session.title }}</span>
          </div>
          <span class="session-meta">
            <small>{{ formatTime(session.updatedAt) }}</small>
          </span>
          <div class="session-actions" @click.stop>
            <el-button
              :icon="Edit"
              size="small"
              link
              title="重命名"
              @click="startRename(session)"
            />
            <el-button
              :icon="Delete"
              size="small"
              link
              type="danger"
              title="删除"
              @click="handleDelete(session)"
            />
          </div>
        </div>

        <div v-if="filteredSessions.length === 0" class="session-empty">
          暂无会话，点击上方按钮新建
        </div>
      </div>
    </template>
  </aside>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ArrowLeft, ArrowRight, Delete, Edit, Plus } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'

const props = defineProps({
  sessions: { type: Array, default: () => [] },
  activeSessionId: { type: [Number, String], default: null },
  loading: { type: Boolean, default: false },
  collapsed: { type: Boolean, default: false },
  assistantName: { type: String, default: 'AI 助手' }
})

const emit = defineEmits(['select', 'create', 'rename', 'delete', 'toggle-collapse'])

const keyword = ref('')
const renamingId = ref(null)
const renameValue = ref('')

const filteredSessions = computed(() => {
  if (!keyword.value) return props.sessions
  const kw = keyword.value.toLowerCase()
  return props.sessions.filter(s =>
    s.title?.toLowerCase().includes(kw) || s.status?.toLowerCase().includes(kw)
  )
})

function handleCreate() {
  emit('create')
}

function startRename(session) {
  renamingId.value = session.id
  renameValue.value = session.title
}

function confirmRename(sessionId) {
  if (renameValue.value.trim()) {
    emit('rename', sessionId, renameValue.value.trim())
  }
  renamingId.value = null
  renameValue.value = ''
}

function cancelRename() {
  renamingId.value = null
  renameValue.value = ''
}

async function handleDelete(session) {
  try {
    await ElMessageBox.confirm(
      `确定要删除会话「${session.title}」吗？删除后不可恢复。`,
      '删除确认',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    emit('delete', session.id)
  } catch {
    // 用户取消
  }
}

function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diffMs = now - date
  const diffMin = Math.floor(diffMs / 60000)
  if (diffMin < 1) return '刚刚'
  if (diffMin < 60) return `${diffMin}分钟前`
  const diffHour = Math.floor(diffMin / 60)
  if (diffHour < 24) return `${diffHour}小时前`
  const diffDay = Math.floor(diffHour / 24)
  if (diffDay < 7) return `${diffDay}天前`
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}
</script>

<style scoped>
.session-column {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #fafbfc;
  border-right: 1px solid #e8e8e8;
}

.column-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid #e8e8e8;
}

.column-header strong {
  font-size: 14px;
  color: #1f1f1f;
}

.column-header span {
  display: block;
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}

.session-search {
  margin: 10px 14px 0;
}

.new-session {
  margin: 8px 14px 0;
  width: calc(100% - 28px);
}

.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px 0;
}

.session-item {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 10px 14px;
  cursor: pointer;
  border-left: 3px solid transparent;
  transition: background 0.15s;
}

.session-item:hover {
  background: #f0f2f5;
}

.session-item.active {
  background: #e8f4ff;
  border-left-color: #409eff;
}

.session-item-main {
  display: flex;
  align-items: center;
  gap: 4px;
}

.session-title {
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.session-rename {
  flex: 1;
}

.session-meta {
  display: flex;
  gap: 8px;
  margin-top: 4px;
}

.session-meta small {
  font-size: 11px;
  color: #aaa;
}

.session-actions {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  display: none;
  gap: 2px;
}

.session-item:hover .session-actions {
  display: flex;
}

.session-empty {
  text-align: center;
  padding: 32px 14px;
  font-size: 13px;
  color: #bbb;
}
</style>
