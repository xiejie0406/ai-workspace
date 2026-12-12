<template>
  <footer class="kf-table-pagination">
    <span class="range-text">{{ rangeText }}</span>
    <el-pagination
      :current-page="currentPage"
      :page-size="pageSize"
      :page-sizes="pageSizes"
      :total="total"
      background
      layout="sizes, prev, pager, next, jumper"
      @update:current-page="emit('update:currentPage', $event)"
      @update:page-size="emit('update:pageSize', $event)"
    />
  </footer>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  total: {
    type: Number,
    default: 0
  },
  currentPage: {
    type: Number,
    default: 1
  },
  pageSize: {
    type: Number,
    default: 20
  },
  pageSizes: {
    type: Array,
    default: () => [10, 20, 50, 100]
  }
})

const emit = defineEmits(['update:currentPage', 'update:pageSize'])

const rangeText = computed(() => {
  if (!props.total) return '共 0 条'
  const start = (props.currentPage - 1) * props.pageSize + 1
  const end = Math.min(props.currentPage * props.pageSize, props.total)
  return `共 ${props.total} 条，当前 ${start}-${end} 条`
})
</script>

<style scoped>
.kf-table-pagination {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0 0;
}

.range-text {
  color: #64748b;
  font-size: 13px;
  white-space: nowrap;
}

@media (max-width: 768px) {
  .kf-table-pagination {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
