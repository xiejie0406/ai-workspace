<template>
  <section class="kf-list-filter-bar">
    <div class="filter-main">
      <slot name="keyword">
        <el-input
          v-if="keyword !== undefined"
          :model-value="keyword"
          class="keyword-input"
          clearable
          :prefix-icon="Search"
          :placeholder="keywordPlaceholder"
          @update:model-value="emit('update:keyword', $event)"
          @keyup.enter="emit('search')"
          @clear="emit('search')"
        />
      </slot>

      <slot />

      <div class="filter-actions">
        <el-button type="primary" :icon="Search" :loading="loading" @click="emit('search')">查询</el-button>
        <el-button plain @click="emit('reset')">重置</el-button>
        <el-button v-if="$slots.more" plain @click="moreVisible = true">更多筛选</el-button>
      </div>
    </div>

    <div v-if="$slots.tags" class="filter-tags">
      <slot name="tags" />
    </div>

    <el-drawer v-if="$slots.more" v-model="moreVisible" title="更多筛选" size="420px" destroy-on-close>
      <div class="more-body">
        <slot name="more" />
      </div>
      <template #footer>
        <el-button @click="emit('reset')">重置</el-button>
        <el-button type="primary" @click="applyMore">应用筛选</el-button>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { Search } from '@element-plus/icons-vue'

defineProps({
  keyword: {
    type: String,
    default: undefined
  },
  keywordPlaceholder: {
    type: String,
    default: '搜索编号 / 名称 / 来源'
  },
  loading: Boolean
})

const emit = defineEmits(['update:keyword', 'search', 'reset'])
const moreVisible = ref(false)

function applyMore() {
  moreVisible.value = false
  emit('search')
}
</script>

<style scoped>
.kf-list-filter-bar {
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.filter-main {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.filter-main :deep(.el-input),
.filter-main :deep(.el-select),
.filter-main :deep(.el-date-editor) {
  width: 190px;
}

.filter-main :deep(.keyword-input),
.filter-main :deep(.keyword) {
  width: min(360px, 100%);
}

.filter-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.filter-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.more-body {
  display: grid;
  gap: 14px;
}

@media (max-width: 768px) {
  .filter-main,
  .filter-actions {
    align-items: stretch;
    width: 100%;
  }

  .filter-main :deep(.el-input),
  .filter-main :deep(.el-select),
  .filter-main :deep(.el-date-editor),
  .filter-main :deep(.keyword-input),
  .filter-main :deep(.keyword) {
    width: 100%;
  }

  .filter-actions {
    margin-left: 0;
  }
}
</style>
