import api from './request';

export interface NodeDefinition {
  id: number;
  nodeType: string;
  displayName: string;
  category: string;
  icon: string;
  inputSchema: string;
  outputSchema: string;
  configSchema: string;
}

export interface WorkflowData {
  name: string;
  description?: string;
  flowData: string;
  engineType?: string;
}

export interface Workflow {
  id: number;
  name: string;
  description: string;
  flowData: string;
  engineType?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApiResult<T> {
  code: number;
  message: string;
  data: T;
}

// 续跑响应会从执行快照构造节点结果，沿用快照已有状态。
export type ExecutionNodeStatus = 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED' | 'SKIPPED';

export interface ExecutionNodeResult {
  nodeId: string;
  nodeName: string;
  status: ExecutionNodeStatus;
  input?: unknown;
  output?: unknown;
  duration?: number;
  error?: string;
}

export interface ExecutionResponse {
  executionId: number;
  status: 'SUCCESS' | 'FAILED' | 'RUNNING';
  inputData?: unknown;
  nodeResults: ExecutionNodeResult[];
  outputData: unknown;
  duration: number;
  errorMessage?: string;
}

export interface ResumeExecutionRequest {
  startNodeId?: string;
  useSnapshotVariables?: boolean;
  modifiedVariables?: Record<string, unknown>;
  skipSuccessNodes?: boolean;
}

export interface ExecutionSnapshot {
  id: number;
  executionId: number;
  flowId: number;
  nodeId: string;
  nodeType: string;
  nodeName?: string;
  status: ExecutionNodeStatus;
  inputData?: Record<string, unknown>;
  outputData?: Record<string, unknown>;
  errorMessage?: string;
  startedAt?: string;
  completedAt?: string;
  duration?: number;
  retryCount?: number;
  executionOrder?: number;
  createdAt?: string;
}

/**
 * 获取所有节点类型
 */
export const getNodeTypes = (): Promise<ApiResult<NodeDefinition[]>> => {
  return api.get('/paiagent/node-types');
};

/**
 * 创建工作流
 */
export const createWorkflow = (data: WorkflowData): Promise<ApiResult<Workflow>> => {
  return api.post('/paiagent/workflows', data);
};

/**
 * 获取工作流列表
 */
export const getWorkflows = (): Promise<ApiResult<Workflow[]>> => {
  return api.get('/paiagent/workflows');
};

/**
 * 获取工作流详情
 */
export const getWorkflow = (id: number): Promise<ApiResult<Workflow>> => {
  return api.get(`/paiagent/workflows/${id}`);
};

/**
 * 更新工作流
 */
export const updateWorkflow = (id: number, data: WorkflowData): Promise<ApiResult<Workflow>> => {
  return api.put(`/paiagent/workflows/${id}`, data);
};

/**
 * 删除工作流
 */
export const deleteWorkflow = (id: number): Promise<ApiResult<void>> => {
  return api.delete(`/paiagent/workflows/${id}`);
};

/**
 * 执行工作流
 */
export const executeWorkflow = (id: number, inputData: string): Promise<ApiResult<any>> => {
  return api.post(`/paiagent/workflows/${id}/execute`, { inputData });
};

/**
 * 获取最近一次执行记录
 */
export const getLatestExecution = (id: number): Promise<ApiResult<ExecutionResponse | null>> => {
  return api.get(`/paiagent/workflows/${id}/executions/latest`);
};

export const getExecutionSnapshots = (
  id: number,
  executionId: number
): Promise<ApiResult<ExecutionSnapshot[]>> => {
  return api.get(`/paiagent/workflows/${id}/executions/${executionId}/snapshots`);
};

export interface ExecutionVariable {
  id: number;
  executionId: number;
  variableName: string;
  variableType: string;
  variableValue: string;
  isModified: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export const getExecutionVariables = (id: number, executionId: number): Promise<ApiResult<ExecutionVariable[]>> =>
  api.get(`/paiagent/workflows/${id}/executions/${executionId}/variables`);

export const resumeWorkflowExecution = (
  id: number,
  executionId: number,
  request: ResumeExecutionRequest = {}
): Promise<ApiResult<ExecutionResponse>> => {
  return api.post(`/paiagent/workflows/${id}/executions/${executionId}/resume`, {
    skipSuccessNodes: true,
    useSnapshotVariables: true,
    ...request,
  });
};

export interface ExecutionEvent {
  eventType: string;
  nodeId?: string;
  nodeName?: string;
  status?: string;
  message?: string;
  data?: any;
  timestamp?: number;
}

export { executeWorkflowStream } from './stream';
