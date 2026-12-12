<template>
  <div class="kf-status" :class="`kf-status--${status}`">
    <span class="dot"></span>
    <span>{{ label }}</span>
    <el-progress
      v-if="showProgress"
      :percentage="progress"
      :show-text="false"
      :stroke-width="4"
      class="status-progress"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: 'ready'
  },
  progress: {
    type: Number,
    default: 0
  }
})

const labelMap = {
  ready: '已就绪',
  indexing: '索引中',
  parsing: '解析中',
  queued: '排队中',
  failed: '失败',
  normal: '正常',
  warning: '注意',
  danger: '偏低',
  new: '新建'
}

const label = computed(() => {
  if (['indexing', 'parsing'].includes(props.status) && props.progress > 0) {
    return `${labelMap[props.status]} ${props.progress}%`
  }
  return labelMap[props.status] || props.status
})

const showProgress = computed(() => ['indexing', 'parsing'].includes(props.status) && props.progress > 0)
</script>

<style scoped>
.kf-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 74px;
  color: #475569;
  font-size: 12px;
  font-weight: 600;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #94a3b8;
}

.kf-status--ready .dot,
.kf-status--normal .dot {
  background: #10b981;
}

.kf-status--indexing .dot,
.kf-status--parsing .dot {
  background: #2563eb;
}

.kf-status--warning .dot {
  background: #f59e0b;
}

.kf-status--danger .dot,
.kf-status--failed .dot {
  background: #ef4444;
}

.kf-status--new .dot,
.kf-status--queued .dot {
  background: #64748b;
}

.status-progress {
  width: 52px;
}
</style>
