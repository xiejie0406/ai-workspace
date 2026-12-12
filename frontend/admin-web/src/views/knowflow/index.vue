<template>
  <BusinessPage><el-card>
    <template #header><h1>KnowFlow 企业智能体</h1></template>
    <p>完整保留知识库、ERP 与原智能体应用。选择业务页面继续，功能与代码逻辑将在迁移后逐项核对。</p>
    <el-input v-model="keyword" placeholder="搜索业务页面" clearable aria-label="搜索业务页面" />
    <nav class="business-links" aria-label="KnowFlow业务页面">
      <router-link v-for="entry in filtered" :key="entry.path" :to="entry.path">{{ entry.title }}</router-link>
      <router-link v-for="entry in assistants" :key="entry.key" :to="`/knowflow/erp-ai/${entry.key}`">AI {{ entry.title }}助手</router-link>
      <router-link to="/knowflow/resources">原项目图稿与样例资源</router-link>
    </nav>
  </el-card></BusinessPage>
</template>
<script setup>
import { computed, ref } from 'vue'
import BusinessPage from './BusinessPage.vue'
import { knowflowPageLinks } from './routes'
const keyword = ref('')
const filtered = computed(() => knowflowPageLinks.filter(entry => entry.title.includes(keyword.value)))
const assistants = [{key:'item',title:'商品'},{key:'quote',title:'报价'},{key:'purchase',title:'采购'},{key:'planning',title:'排产'},{key:'finance',title:'财务'}]
</script>
<style scoped>
h1 { font-size:22px; margin:0; } p { line-height:1.7; }
.business-links { display:grid; grid-template-columns:repeat(auto-fill,minmax(160px,1fr)); gap:12px; margin-top:20px; }
.business-links a { padding:16px; color:var(--el-color-primary); background:#f4f7fa; border-radius:6px; }
.business-links a:focus-visible { outline:2px solid var(--el-color-primary); }
</style>
