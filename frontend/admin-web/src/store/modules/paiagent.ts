import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Node, Edge } from '@vue-flow/core'
import { createDefaultWorkflowNodes, normalizeWorkflowNodes } from '@/views/paiagent/utils/workflowNode'
export const usePaiagentStore = defineStore('paiagentWorkflow', () => {
 const nodes = ref<Node[]>(createDefaultWorkflowNodes()), edges = ref<Edge[]>([]), workflowId = ref<number>(), selectedId = ref(''), dirty = ref(false)
 const reset = () => { nodes.value = createDefaultWorkflowNodes(); edges.value = []; workflowId.value = undefined; selectedId.value = ''; dirty.value = false }
 const load = (data: {nodes: Node[]; edges: Edge[]}) => { nodes.value = normalizeWorkflowNodes(data.nodes || []); edges.value = data.edges || []; selectedId.value = ''; dirty.value = false }
 return { nodes, edges, workflowId, selectedId, dirty, reset, load }
})
