<template>
  <section class="knowflow-module">
    <div class="module-tools">
      <router-link to="/knowflow/index">KnowFlow 工作区</router-link>
      <span>账号、菜单与访问权限由若依管理</span>
      <el-switch v-model="demoMode" active-text="允许接口演示回退" inactive-text="禁用接口演示回退" />
    </div>
    <el-alert v-if="hasDemoLogic" title="此页保留原项目演示、占位或接口失败后的样例逻辑，样例展示与本地操作不代表正式业务成功；相关逻辑待后续逐项核对。" type="warning" :closable="false" show-icon />
    <slot />
  </section>
</template>
<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { demoMode } from '@/components/knowflow/demoMode'
const route = useRoute()
const hasDemoLogic = computed(() => !['LoveMaster', 'SuperAgent', 'MedicalConsult'].includes(String(route.meta.knowflowSourceName)))
</script>
<style scoped>
.knowflow-module { padding:16px; min-width:0; color:#172033; background:#f6f8fb; font-family:'Microsoft YaHei',sans-serif; }
.module-tools { display:flex; gap:16px; align-items:center; flex-wrap:wrap; margin-bottom:12px; font-size:14px; }
.module-tools a { color:var(--el-color-primary); font-weight:600; }
.module-tools span { color:#606266; }
.knowflow-module :deep(*) { box-sizing:border-box; }
.knowflow-module :deep(button), .knowflow-module :deep(input), .knowflow-module :deep(textarea) { font:inherit; }
.knowflow-module :deep(.el-alert) { margin-bottom:12px; }
</style>
