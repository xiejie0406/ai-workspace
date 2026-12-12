<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getWorkflows, getLatestExecution, type Workflow, type ExecutionResponse } from '@/api/paiagent/workflow'
import DebugDrawer from './components/DebugDrawer.vue'
const flows=ref<Workflow[]>([]),rows=ref<{flow:Workflow;execution:ExecutionResponse|null}[]>([]),loading=ref(false),error=ref(''),open=ref(false),current=ref<Workflow>()
async function load(){loading.value=true;error.value='';try{flows.value=(await getWorkflows()).data;const results=await Promise.allSettled(flows.value.map(async flow=>({flow,execution:(await getLatestExecution(flow.id)).data})));rows.value=results.flatMap(result=>result.status==='fulfilled'?[result.value]:[]);if(results.some(result=>result.status==='rejected'))error.value='部分流程执行记录未加载，请检查权限后刷新。'}catch(e){error.value=String(e)}finally{loading.value=false}}
onMounted(load)
</script>
<template><section class="app-container"><h2>执行记录</h2><el-button @click="load">刷新</el-button><el-alert title="按流程展示最近执行；完整历史检索不属于原项目已实现能力。" type="info" :closable="false" /><el-alert v-if="error" :title="error" type="error" :closable="false" /><el-table v-loading="loading" :data="rows"><el-table-column prop="flow.name" label="工作流" /><el-table-column prop="flow.engineType" label="引擎" /><el-table-column prop="execution.executionId" label="运行编号" /><el-table-column label="结果"><template #default="{row}">{{ row.execution?.status || '尚未运行' }}</template></el-table-column><el-table-column prop="execution.duration" label="耗时（ms）" /><el-table-column label="操作"><template #default="{row}"><el-button :disabled="!row.execution" link @click="current=row.flow;open=true">查看节点与快照</el-button></template></el-table-column></el-table><DebugDrawer v-model="open" :workflow-id="current?.id" :engine-type="current?.engineType" read-only /></section></template>
<style scoped>.el-alert{margin:16px 0}</style>
