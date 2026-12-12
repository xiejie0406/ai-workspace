<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getSkills, getSkill, getSkillReference, type SkillSummary, type Skill } from '@/api/paiagent/skill'
defineProps<{ modelValue?: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const skills = ref<SkillSummary[]>([]), detail = ref<Skill>(), reference = ref(''), open = ref(false), error = ref('')
onMounted(async () => { try { skills.value = (await getSkills()).data } catch (e) { error.value = String(e) } })
async function inspect(name: string) { detail.value = (await getSkill(name)).data; reference.value = ''; open.value = true }
</script>
<template>
  <el-select :model-value="modelValue" clearable placeholder="不使用技能" @update:model-value="emit('update:modelValue', $event)"><el-option v-for="skill in skills" :key="skill.name" :label="skill.name + ' · ' + skill.description" :value="skill.name" /></el-select>
  <el-button v-if="modelValue" link @click="inspect(modelValue)">查看技能正文与引用</el-button><el-text v-if="error" type="danger">{{ error }}</el-text>
  <el-dialog v-model="open" :title="detail?.name" width="720px" append-to-body><pre>{{ detail?.content }}</pre><el-button v-for="name in detail?.references" :key="name" @click="async () => reference = (await getSkillReference(detail!.name, name)).data">{{ name }}</el-button><pre v-if="reference">{{ reference }}</pre></el-dialog>
</template>
<style scoped>pre{white-space:pre-wrap;overflow-wrap:anywhere;max-height:50vh;overflow:auto}</style>
