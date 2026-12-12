<script setup lang="ts">
import { computed } from 'vue'
const props = defineProps<{ modelValue: any[]; references?: {label:string; value:string}[]; output?: boolean; mapped?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: any[]] }>()
const rows = computed(() => props.modelValue || [])
function update(index: number, key: string, value: any) { emit('update:modelValue', rows.value.map((row, i) => i === index ? { ...row, [key]: value } : row)) }
</script>
<template>
  <div v-for="(row,index) in rows" :key="index" class="parameter-row">
    <el-input :model-value="row.name" aria-label="参数名" placeholder="参数名" @update:model-value="update(index,'name',$event)" />
    <template v-if="!output"><el-select :model-value="row.type || 'input'" aria-label="值来源" @update:model-value="update(index,'type',$event)"><el-option label="固定值" value="input" /><el-option label="上游引用" value="reference" /></el-select><el-select v-if="row.type === 'reference'" :model-value="row.referenceNode" filterable allow-create aria-label="上游字段" placeholder="节点.字段" @update:model-value="update(index,'referenceNode',$event)"><el-option v-for="ref in references" :key="ref.value" :label="ref.label" :value="ref.value" /></el-select><el-input v-else :model-value="row.value" aria-label="固定值" @update:model-value="update(index,'value',$event)" /></template>
    <template v-else-if="mapped"><el-input :model-value="row.value" aria-label="结果字段映射" placeholder="结果字段，如 imageUrl" @update:model-value="update(index,'value',$event)" /></template>
    <template v-else><el-text>文本输出</el-text><el-input :model-value="row.description" aria-label="输出描述" placeholder="描述" @update:model-value="update(index,'description',$event)" /></template>
    <el-button type="danger" link aria-label="删除参数" @click="emit('update:modelValue', rows.filter((_,i) => i !== index))">删除</el-button>
  </div>
  <el-button size="small" @click="emit('update:modelValue',[...rows,{name:'',type:output?'string':'input',value:''}])">添加参数</el-button>
</template>
<style scoped>.parameter-row{display:flex;gap:6px;margin-bottom:8px;flex-wrap:wrap}.parameter-row>.el-input{flex:1;min-width:90px}.parameter-row>.el-select{width:110px}</style>
