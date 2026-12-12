<template>
  <aside class="citation-panel">
    <div class="panel-header">
      <div>
        <h2>引用来源</h2>
        <p>答案依据与命中文档</p>
      </div>
      <el-tag :type="citations.length ? 'success' : 'info'" effect="light">
        {{ citations.length ? '可信' : '待回答' }}
      </el-tag>
    </div>

    <div v-if="citations.length" class="citation-list">
      <button
        v-for="item in citations"
        :key="item.id"
        class="citation-card"
        :class="{ active: item.id === activeId }"
        @click="$emit('select', item.id)"
      >
        <div class="citation-title">
          <span class="citation-index">{{ item.id }}</span>
          <strong>{{ item.document }}</strong>
        </div>
        <div class="citation-meta">{{ item.location }}</div>
        <p>{{ item.snippet }}</p>
        <div class="citation-footer">
          <el-tag size="small" :type="item.confidence === 'high' ? 'success' : 'warning'">
            可信度 {{ confidenceText(item.confidence) }}
          </el-tag>
          <span>查看原文</span>
        </div>
      </button>
    </div>

    <div v-else class="empty-citations">
      <strong>暂无引用</strong>
      <span>发送问题后，这里会展示后端 RAG 实际命中的文档分段。</span>
    </div>
  </aside>
</template>

<script setup>
defineProps({
  citations: {
    type: Array,
    default: () => []
  },
  activeId: Number
})

defineEmits(['select'])

const confidenceText = confidence => {
  const textMap = {
    high: '高',
    medium: '中',
    low: '低'
  }
  return textMap[confidence] || confidence || '未知'
}
</script>

<style scoped>
.citation-panel {
  width: 320px;
  min-width: 320px;
  height: 100%;
  min-height: 0;
  padding: 18px;
  overflow-y: auto;
  background: #fff;
  border-left: 1px solid #e5e7eb;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

h2 {
  margin: 0;
  color: #172033;
  font-size: 16px;
}

.panel-header p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 12px;
}

.citation-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.citation-card {
  width: 100%;
  padding: 14px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.citation-card.active {
  background: #ecfeff;
  border-color: #14b8a6;
  box-shadow: inset 3px 0 0 #0f766e;
}

.citation-title {
  display: flex;
  gap: 8px;
  align-items: center;
  color: #172033;
  font-size: 13px;
}

.citation-title strong {
  overflow-wrap: anywhere;
}

.citation-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 20px;
  height: 20px;
  color: #fff;
  font-size: 12px;
  border-radius: 50%;
  background: #0f766e;
}

.citation-meta {
  margin-top: 8px;
  color: #64748b;
  font-size: 12px;
}

.citation-card p {
  margin: 10px 0;
  color: #475569;
  font-size: 13px;
  line-height: 1.6;
}

.citation-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
}

.empty-citations {
  display: grid;
  gap: 8px;
  padding: 18px;
  color: #64748b;
  line-height: 1.6;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.empty-citations strong {
  color: #172033;
}

@media (max-width: 1180px) {
  .citation-panel {
    display: none;
  }
}
</style>
