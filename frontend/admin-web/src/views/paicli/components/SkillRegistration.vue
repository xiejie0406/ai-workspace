<template>
  <el-dialog v-model="visible" :title="selectedId ? '更新并批准 Skill 正文' : '登记并批准 Skill'" width="760px" class="pc-dialog" :close-on-click-modal="false" :before-close="close">
    <el-alert title="请核对完整正文及来源。批准只针对本次摘要，不增加工具或文件操作权限；修改后须重新批准。" type="warning" :closable="false" />
    <el-form label-width="110px" :disabled="busy">
      <el-form-item label="名称"><el-input v-model="form.name" :disabled="!!selectedId" maxlength="128" placeholder="例如 java-review" /></el-form-item>
      <el-form-item label="描述"><el-input v-model="form.description" maxlength="2000" /></el-form-item>
      <el-form-item label="来源层"><el-select v-model="form.scope"><el-option label="用户补充（当前目录）" value="USER" /><el-option label="项目规则（当前目录）" value="PROJECT" /></el-select></el-form-item>
      <el-form-item label="完整正文"><el-input v-model="form.content" type="textarea" :rows="12" placeholder="粘贴完整 SKILL.md；内容不会自动执行。" /></el-form-item>
      <el-form-item label="批准摘要"><code class="pc-skill-hash">{{ hash || '填写正文后计算 SHA-256' }}</code></el-form-item>
      <el-form-item label="来源确认"><el-checkbox v-model="confirmed">已核对本次全文和来源，批准以上摘要</el-checkbox></el-form-item>
    </el-form>
    <el-alert v-if="error" :title="error" type="error" :closable="false" />
    <template #footer><el-button :disabled="busy" @click="close()">取消</el-button><el-button type="primary" :loading="busy" :disabled="!canSave" @click="submit">保存并批准</el-button></template>
  </el-dialog>
</template>
<script setup lang="ts">
import { computed, ref, reactive, watch } from 'vue'
import { getSkill, saveSkill } from '@/api/paicli/connections'
import type { PcSkill, PcSkillRegistration } from '@/types/paicli'
import { checkPermi } from '@/utils/permission'
import { errorText, operationKeys } from '../model'
const props = defineProps<{ directoryContextId: string }>()
const emit = defineEmits<{ saved: [] }>()
const visible = ref(false), busy = ref(false), error = ref(''), hash = ref(''), confirmed = ref(false), selectedId = ref('')
const form = reactive({ name: '', description: '', scope: 'PROJECT' as 'USER'|'PROJECT', content: '' })
let version = 0, generation = 0, enabled = true, extras: Pick<PcSkillRegistration,'references'|'referenceOverlay'> = {}
const keys = operationKeys()
const canSave = computed(() => !!props.directoryContextId && checkPermi(['paicli:connection:manage']) && /^[a-z0-9][a-z0-9-]{0,127}$/.test(form.name) && !!form.content.trim() && !!hash.value && confirmed.value && !busy.value)
async function digest(text: string) {
  if (!globalThis.crypto?.subtle) throw new Error('当前页面不能计算摘要，请使用 HTTPS 或本机回环地址。')
  return Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(text))),n=>n.toString(16).padStart(2,'0')).join('')
}
watch(() => [form.name,form.scope,form.description,form.content], async () => {
  const g = ++generation; confirmed.value = false; hash.value = ''
  if (!form.content.trim()) return
  try { const value = await digest(form.content); if (g === generation) hash.value = value } catch (cause) { if (g === generation) error.value = errorText(cause) }
}, { flush: 'sync' })
watch(() => props.directoryContextId, () => { generation++; visible.value = false; selectedId.value = ''; confirmed.value = false; hash.value = ''; error.value = '' })
async function open(skill?: PcSkill) {
  if (!props.directoryContextId || busy.value || !checkPermi(['paicli:connection:manage'])) return
  const directory = props.directoryContextId; generation++
  error.value = ''; confirmed.value = false; hash.value = ''; selectedId.value = ''; version = 0; extras = {}
  enabled = true; Object.assign(form,{ name:'',description:'',scope:'PROJECT',content:'' }); visible.value = true
  const g = generation
  if (!skill) return
  busy.value = true
  try {
    const value = (await getSkill(skill.id)).data
    if (directory !== props.directoryContextId || g !== generation) return
    if (value.scope === 'BUILTIN') throw new Error('内置来源请以新的用户或项目层登记，不能覆盖内置来源记录。')
    selectedId.value = value.id; version = value.version; enabled = value.configuredEnabled ?? value.enabled
    extras = { references: value.references, referenceOverlay: value.referenceOverlay }
    Object.assign(form,{ name:value.name,description:value.description || '',scope:value.scope,content:value.content || '' })
  } catch (cause) { if (directory === props.directoryContextId) error.value = errorText(cause) }
  finally { busy.value = false }
}
async function submit() {
  if (!canSave.value) return
  busy.value = true; error.value = ''
  const directory = props.directoryContextId
  const data: PcSkillRegistration = { ...extras, ...form, directoryContextId:directory, sha256:hash.value, enabled, ...(selectedId.value ? {id:selectedId.value,version} : {}) }
  try {
    // 冻结可见摘要与正文；计算期间切换目录或改动正文不能提交旧批准。
    if (await digest(data.content) !== data.sha256 || directory !== props.directoryContextId || !confirmed.value || !checkPermi(['paicli:connection:manage'])) return
    await saveSkill(data,keys.get(data)); keys.done(data)
    if (directory !== props.directoryContextId) return
    visible.value = false; confirmed.value = false; emit('saved')
  } catch (cause) { if (directory === props.directoryContextId) error.value = errorText(cause) }
  finally { busy.value = false }
}
function close(done?: () => void) { if (busy.value) return; generation++; visible.value = false; confirmed.value = false; done?.() }
defineExpose({ open })
</script>
<style scoped>.pc-skill-hash{overflow-wrap:anywhere;line-height:1.6}</style>
