<template>
  <div class="kf-paginated-table">
    <el-table
      v-bind="$attrs"
      :data="pagedRows"
      @row-click="emit('row-click', $event)"
      @current-change="emit('current-change', $event)"
      @selection-change="emit('selection-change', $event)"
      @sort-change="emit('sort-change', $event)"
    >
      <slot />
    </el-table>
    <KfTablePagination
      v-if="showPagination"
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :total="data.length"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import KfTablePagination from '@/components/knowflow/business/KfTablePagination.vue'

defineOptions({ inheritAttrs: false })

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  },
  defaultPageSize: {
    type: Number,
    default: 20
  },
  showPagination: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['row-click', 'current-change', 'selection-change', 'sort-change'])
const currentPage = ref(1)
const pageSize = ref(props.defaultPageSize)

const pagedRows = computed(() => {
  if (!props.showPagination) return props.data
  const start = (currentPage.value - 1) * pageSize.value
  return props.data.slice(start, start + pageSize.value)
})

watch(
  () => props.data.length,
  (total) => {
    const maxPage = Math.max(1, Math.ceil(total / pageSize.value))
    if (currentPage.value > maxPage) {
      currentPage.value = maxPage
    }
  }
)

watch(pageSize, () => {
  currentPage.value = 1
})
</script>

<style scoped>
.kf-paginated-table {
  min-width: 0;
}
</style>
