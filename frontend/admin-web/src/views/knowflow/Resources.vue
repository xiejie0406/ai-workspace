<template><el-card><template #header>原项目图稿与样例资源</template><p>以下文件为原项目静态样例，不代表正式业务数据。</p><ul><li v-for="entry in entries" :key="entry.name"><a :href="entry.url" target="_blank" rel="noopener noreferrer">{{ entry.name }}</a></li></ul></el-card></template>
<script setup>
const assets = import.meta.glob('/src/components/knowflow/assets/public/**/*', { eager:true, query:'?url', import:'default' })
const entries = Object.entries(assets).map(([name,url]) => ({name:name.split('/public/')[1],url}))
</script>
