<script setup lang="ts">
import { VueFlow, Handle, Position, useVueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import { Controls } from '@vue-flow/controls'
import { MiniMap } from '@vue-flow/minimap'
import { usePaiagentStore } from '@/store/modules/paiagent'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/core/dist/theme-default.css'
import '@vue-flow/controls/dist/style.css'
import '@vue-flow/minimap/dist/style.css'
const store = usePaiagentStore()
const { addEdges, screenToFlowCoordinate } = useVueFlow()
const emit = defineEmits<{ select: [id: string] }>()
function drop(event: DragEvent) {
  const type = event.dataTransfer?.getData('application/paiagent-type')
  if (!type) return
  store.nodes.push({ id: `${type}-${crypto.randomUUID()}`, type: 'workflow', position: screenToFlowCoordinate({ x: event.clientX, y: event.clientY }), data: { type, label: event.dataTransfer?.getData('application/paiagent-label') || type, inputParams: [], outputParams: [], ...(type === 'condition' ? { conditions: [] } : {}), ...(type === 'image_generate' ? { inputParams:[{name:'prompt',type:'reference',value:''}],outputParams:[{name:'image_url',value:'imageUrl'}] } : {}), ...(type === 'video_generate' ? { inputParams:[{name:'prompt',type:'reference',value:''}],outputParams:[{name:'video_url',value:'videoUrl'}] } : {}) } })
  store.dirty = true
}
</script>
<template>
  <VueFlow v-model:nodes="store.nodes" v-model:edges="store.edges" fit-view-on-init :snap-to-grid="true" :snap-grid="[16,16]" :default-edge-options="{ type: 'smoothstep', markerEnd: MarkerType.ArrowClosed }" @connect="connection => { addEdges(connection); store.dirty = true }" @node-click="({ node }) => emit('select', node.id)" @node-drag-stop="store.dirty = true" @nodes-change="changes => { if (changes.some(change => change.type === 'remove')) store.dirty = true }" @edges-change="changes => { if (changes.some(change => change.type === 'remove')) store.dirty = true }" @drop="drop" @dragover.prevent>
    <template #node-workflow="{ data, selected }">
      <div class="node-card" :class="{ selected }">
        <Handle v-if="data.type !== 'input'" type="target" :position="Position.Top" />
        <strong>{{ data.label || data.type }}</strong><small>{{ data.type }}</small>
        <p v-if="data.model || data.provider">{{ data.model || data.provider }}</p>
        <p v-if="data.skillName">技能 · {{ data.skillName }}</p>
        <p v-if="data.knowledgeBaseId">知识库 · {{ data.knowledgeBaseName || data.knowledgeBaseId }}</p>
        <p v-if="data.agentStrategy === 'react' || data.type === 'react_agent'">ReAct · 最多 {{ data.maxSteps || 5 }} 步</p>
        <template v-if="data.type === 'condition'">
          <p v-for="(condition, index) in data.conditions || []" :key="condition.id">{{ index + 1 }}. {{ condition.field }} {{ condition.operator }} {{ condition.value }}</p>
          <span>默认分支</span>
          <Handle v-for="(condition, index) in data.conditions || []" :id="condition.id" :key="condition.id" type="source" :position="Position.Bottom" :style="{ left: `${(index + 1) * 100 / ((data.conditions?.length || 0) + 2)}%` }" />
          <Handle id="default" type="source" :position="Position.Bottom" :style="{ left: `${((data.conditions?.length || 0) + 1) * 100 / ((data.conditions?.length || 0) + 2)}%` }" />
        </template>
        <Handle v-else-if="data.type !== 'output'" type="source" :position="Position.Bottom" />
        <footer>{{ data.inputParams?.length || 0 }} 输入 / {{ data.outputParams?.length || 0 }} 输出</footer>
      </div>
    </template>
    <Background :gap="18" pattern-color="#d8dee9" /><Controls /><MiniMap pannable zoomable />
  </VueFlow>
</template>
<style scoped>
.node-card{min-width:190px;max-width:260px;background:var(--el-bg-color);border:1px solid var(--el-border-color);border-top:3px solid var(--el-color-primary);border-radius:8px;padding:14px;color:var(--el-text-color-primary);box-shadow:0 2px 8px #0000000a}.node-card.selected{outline:2px solid var(--el-color-primary)}strong{display:block;font-size:14px}small,footer{font-size:11px;color:var(--el-text-color-secondary)}p{font-size:12px;margin:8px 0;overflow-wrap:anywhere}footer{border-top:1px solid var(--el-border-color-lighter);margin-top:12px;padding-top:8px}
</style>
