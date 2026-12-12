<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import ParameterEditor from './ParameterEditor.vue'
import SkillSelector from './SkillSelector.vue'
import { isLlmNodeType, getProviderFromNodeType, normalizeProviderKey } from '../utils/provider'
import { referenceableParameters } from '../utils/workflowReferences'
import { uploadWorkflowImage } from '@/api/paiagent/media'
import type { LLMGlobalConfig } from '@/api/paiagent/llmConfig'
const props = defineProps<{ node: any; nodes: any[]; edges: any[]; models: LLMGlobalConfig[]; knowledge: any[]; tools: any[] }>()
const emit = defineEmits<{ change: []; remove: [] }>()
const data = computed(() => props.node.data)
watch(() => props.node.data, () => emit('change'), { deep: true })
const llm = computed(() => isLlmNodeType(data.value.type)), media = computed(() => ['image_generate','video_generate','vision_analyze'].includes(data.value.type))
const imageField = computed(() => data.value.type === 'vision_analyze' ? 'imageUrl' : 'referenceImageUrl')
const availableModels = computed(() => data.value.type === 'tts' ? props.models.filter(model => ['qwen','step'].includes(normalizeProviderKey(model.provider))) : getProviderFromNodeType(data.value.type) ? props.models.filter(model => normalizeProviderKey(model.provider) === getProviderFromNodeType(data.value.type)) : props.models)
const imageSizes = computed(() => {
 const model = data.value.model || props.models.find(model => model.id === data.value.configId)?.imageModel
 return model === 'step-image-edit-2'?['768x1360','896x1184','1024x1024','1184x896','1360x768']:['1280x800','1024x1024','800x1280','768x768','512x512','2K']
})
const advanced = ref(''), advancedError = ref('')
watch(() => props.node.id, () => { advanced.value = JSON.stringify(data.value, null, 2); advancedError.value = '' }, { immediate: true })
const references = computed(() => referenceableParameters(props.node.id, props.nodes, props.edges))
function selectModel(id: number) {
  const model = props.models.find(m => m.id === id)
  if (model) {
    // 选择全局配置时清除旧模型覆盖，由后端按本节点能力解析所选配置。
    Object.assign(data.value,{configId:id,provider:model.provider,model:''})
    if(data.value.type === 'tts') Object.assign(data.value,{voice:model.provider === 'step'?'cixingnansheng':model.provider === 'qwen'?'Cherry':'',languageType:'Auto'})
    if(data.value.type === 'image_generate' && model.provider === 'step') Object.assign(data.value,{size:model.imageModel === 'step-image-edit-2'?'768x1360':'1280x800',steps:model.imageModel === 'step-image-edit-2'?8:50,cfgScale:model.imageModel === 'step-image-edit-2'?1:7.5,textMode:true})
    delete data.value.apiKey; delete data.value.apiUrl; emit('change')
  }
}
async function image(event: Event) { const input = event.target as HTMLInputElement; if (!input.files?.[0]) return; const result = await uploadWorkflowImage(input.files[0]); data.value[data.value.type === 'vision_analyze' ? 'imageUrl' : 'referenceImageUrl'] = result.data.url; emit('change'); input.value = '' }
function applyAdvanced() {
  try { const next = JSON.parse(advanced.value); if (!next || Array.isArray(next) || typeof next !== 'object') throw new Error('节点配置必须为对象'); if ('apiKey' in next) throw new Error('凭据必须在模型配置中托管，不能进入流程'); Object.assign(data.value,next); emit('change'); advancedError.value = '' } catch (e) { advancedError.value = String(e) }
}
function addCondition() { (data.value.conditions ||= []).push({id:'condition_'+crypto.randomUUID(),field:'',operator:'eq',value:''}); emit('change') }
function syncMcpTools() {
  const names = new Set(props.tools.map(tool => tool.toolName))
  const selectedNames = props.tools.filter(tool => data.value.mcpToolIds?.includes(String(tool.id))).map(tool => tool.toolName)
  data.value.tools = [...new Set([...(data.value.tools || []).filter((name:string) => !names.has(name)), ...selectedNames, ...(selectedNames.includes('web_search')?['web_fetch']:[])])]
  emit('change')
}
const numericFields = computed(() => llm.value ? [['temperature','温度',0,2,0.1],['maxSteps','最大步骤',1,20,1],['memoryTopK','记忆召回数量',1,100,1],['knowledgeTopK','知识命中数量',1,100,1],['knowledgeScoreThreshold','知识相似度阈值',0,1,0.05]] : data.value.type === 'tts' ? [['speed','语速',0.1,3,0.1],['volume','音量',0,10,0.1],['sampleRate','采样率',8000,48000,1000]] : data.value.type === 'image_generate' ? [['steps','生成步数',1,100,1],['cfgScale','提示词遵循度',0,30,0.5],['seed','随机种子',-1,2147483647,1]] : data.value.type === 'video_generate' ? [['duration','时长（秒）',1,120,1]] : ['knowledge_retrieve','memory_retrieve'].includes(data.value.type) ? [['topK','召回数量',1,100,1]] : data.value.type === 'web_search' ? [['limit','搜索结果数量',1,50,1]] : [])
</script>
<template>
  <el-form label-position="top" @change="emit('change')">
    <el-form-item label="节点名称"><el-input v-model="data.label" /></el-form-item>
    <el-text type="info">节点类型：{{ data.type }}</el-text>
    <template v-if="llm || media || data.type === 'tts'">
      <el-form-item label="已授权模型配置"><el-select v-model="data.configId" clearable @change="selectModel"><el-option v-for="model in availableModels" :key="model.id" :value="model.id" :label="`${model.configName} · ${model.provider}`" /></el-select></el-form-item>
      <el-alert v-if="data.configId && !availableModels.some(m => m.id === data.configId)" title="模型配置不可用，请重新选择已授权配置" type="warning" :closable="false" />
      <el-form-item v-if="llm || data.type === 'tts'" label="配置模型"><el-input :model-value="models.find(model => model.id === data.configId)?.[data.type === 'tts' ? 'ttsModel' : 'model'] || models.find(model => model.id === data.configId)?.model || ''" readonly /><el-text type="info">模型由所选全局配置决定。</el-text></el-form-item><el-form-item v-else label="模型覆盖（留空沿用配置）"><el-input v-model="data.model" /></el-form-item>
    </template>
    <template v-if="llm">
      <el-form-item label="提示词"><el-input v-model="data.prompt" type="textarea" :rows="5" placeholder="使用双花括号引用输入参数" /></el-form-item>
      <el-form-item v-if="data.type !== 'react_agent'" label="智能体策略"><el-select v-model="data.agentStrategy"><el-option label="单次模型调用" value="none" /><el-option label="ReAct 多步工具调用" value="react" /></el-select></el-form-item>
      <el-form-item label="技能"><SkillSelector v-model="data.skillName" @update:model-value="emit('change')" /></el-form-item>
      <el-form-item label="工具白名单"><el-select v-model="data.tools" multiple><el-option v-for="tool in ['web_search','web_fetch','memory_write','memory_retrieve','knowledge_retrieve']" :key="tool" :value="tool" /></el-select></el-form-item>
      <el-form-item label="MCP 工具"><el-select v-model="data.mcpToolIds" multiple @change="syncMcpTools"><el-option v-for="tool in tools" :key="tool.id" :value="String(tool.id)" :label="tool.name" /></el-select></el-form-item>
      <el-form-item label="启用记忆召回"><el-switch v-model="data.memoryEnabled" @change="emit('change')" /></el-form-item>
    </template>
    <el-form-item v-if="llm || data.type.startsWith('knowledge_')" label="知识库"><el-select v-model="data.knowledgeBaseId" clearable @change="data.knowledgeBaseName = knowledge.find(k => String(k.id) === data.knowledgeBaseId)?.name"><el-option v-for="base in knowledge" :key="base.id" :value="String(base.id)" :label="base.name" /></el-select></el-form-item>
    <template v-if="data.type === 'condition'">
      <div v-for="(condition,index) in data.conditions || []" :key="condition.id" class="condition-rule">
        <el-input v-model="condition.field" placeholder="字段路径，例如 score" aria-label="条件字段" />
        <el-select v-model="condition.operator" aria-label="比较方式"><el-option v-for="operator in ['eq','neq','gt','gte','lt','lte','contains','notContains','isEmpty','isNotEmpty','startsWith','endsWith']" :key="operator" :value="operator" /></el-select>
        <el-input v-model="condition.value" placeholder="比较值" aria-label="条件值" /><el-button link type="danger" @click="data.conditions.splice(index,1); emit('change')">删除条件</el-button>
        <small>分支连接点：{{ condition.id }}</small>
      </div>
      <el-button @click="addCondition">添加条件分支</el-button>
      <el-alert title="按条件顺序匹配；未命中走 default 连接点。删除条件后请核对对应连线。" type="info" :closable="false" />
    </template>
    <template v-if="data.type === 'tts'">
      <el-form-item v-for="field in [['voice','音色'],['languageType','语言'],['instruction','合成指令']]" :key="field[0]" :label="field[1]"><el-input v-model="data[field[0]]" /></el-form-item>
    </template>
    <el-form-item v-for="field in numericFields" :key="String(field[0])" :label="String(field[1])"><el-input-number v-model="data[String(field[0])]" :min="Number(field[2])" :max="Number(field[3])" :step="Number(field[4])" @change="emit('change')" /></el-form-item>
    <el-form-item v-if="['web_search','knowledge_retrieve','memory_retrieve'].includes(data.type)" label="查询内容"><el-input v-model="data.query" type="textarea" /></el-form-item>
    <el-form-item v-if="data.type === 'web_fetch'" label="URL 列表"><el-input v-model="data.urls" type="textarea" /></el-form-item>
    <template v-if="['knowledge_upsert','memory_write'].includes(data.type)"><el-form-item label="写入内容"><el-input v-model="data.content" type="textarea" /></el-form-item><el-form-item label="标签"><el-input v-model="data.tags" /></el-form-item><el-form-item label="作用域"><el-input v-model="data.scope" /></el-form-item></template>
    <template v-if="media"><el-form-item v-if="data.type !== 'vision_analyze'" label="提示词"><el-input v-model="data.prompt" type="textarea" /></el-form-item><el-form-item :label="data.type === 'vision_analyze' ? '分析图片' : '参考图片'"><el-input v-model="data[imageField]" /><input type="file" accept="image/*" aria-label="上传参考图片" @change="image" /><el-image v-if="/^https?:\/\//.test(data[imageField] || '')" :src="data[imageField]" fit="contain" style="max-height:120px" /></el-form-item></template>
    <template v-if="data.type === 'vision_analyze'"><el-form-item label="质检要求"><el-input v-model="data.criteria" type="textarea" /></el-form-item><el-form-item label="分析视频地址"><el-input v-model="data.videoUrl" /></el-form-item></template><el-form-item v-if="data.type === 'image_generate'" label="图片尺寸"><el-select v-model="data.size" filterable allow-create placeholder="选择或填写模型支持的尺寸"><el-option v-for="size in imageSizes" :key="size" :value="size" /></el-select></el-form-item>
    <el-form-item v-if="data.type === 'image_generate'" label="文字优化"><el-switch v-model="data.textMode" @change="emit('change')" /></el-form-item>
    <el-form-item v-if="data.type === 'image_generate'" label="负面提示词"><el-input v-model="data.negativePrompt" type="textarea" /></el-form-item>
    <el-divider>输入参数</el-divider><ParameterEditor v-model="data.inputParams" :references="references" @update:model-value="emit('change')" />
    <el-divider>输出参数</el-divider><ParameterEditor v-model="data.outputParams" :references="references" :output="data.type !== 'output'" :mapped="['tts','image_generate','video_generate'].includes(data.type)" @update:model-value="emit('change')" />
    <el-form-item v-if="data.type === 'output'" label="回答内容模板"><el-input v-model="data.responseContent" type="textarea" :rows="4" /></el-form-item>
    <el-collapse><el-collapse-item title="完整节点配置（兼容已有字段）"><el-button size="small" @click="advanced=JSON.stringify(data,null,2)">读取当前配置</el-button><el-input v-model="advanced" type="textarea" :rows="12" aria-label="完整节点JSON" /><el-text v-if="advancedError" type="danger">{{ advancedError }}</el-text><el-button @click="applyAdvanced">应用配置</el-button></el-collapse-item></el-collapse>
    <el-button type="danger" plain @click="emit('remove')">删除节点及关联连线</el-button>
  </el-form>
</template>
<style scoped>.el-form-item{margin-top:16px}.el-select{width:100%}.condition-rule{display:grid;gap:6px;border:1px solid var(--el-border-color);padding:10px;margin:10px 0}.el-alert{margin-top:12px}</style>
