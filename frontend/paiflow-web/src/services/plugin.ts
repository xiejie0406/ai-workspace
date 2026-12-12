import {
  preparePluginAuthorization,
  pluginAuthorizationScopeGuard,
} from './plugin-authorization';
import type { PluginAuthorizationHandle } from './plugin-authorization';
import http from '@/utils/http';
import { PageData, ToolItem } from '@/types/resource';
import { DebugToolParams, MCPToolDetail } from '@/types/plugin-store';
import { message } from 'antd';
import useSpaceStore from '@/store/space-store';

type ToolPreview = {
  id: string;
  revision: number;
  version?: string;
  operationId?: string;
};
const toolPreviews = new Map<string, ToolPreview>();
function toolScope(): string | null {
  const token = localStorage.getItem('accessToken');
  const space = useSpaceStore.getState();
  return token
    ? `${token}\u0000${space.spaceType}\u0000${space.enterpriseId || ''}\u0000${space.spaceId || ''}`
    : null;
}
function rememberTool(value: unknown, scope: string | null): void {
  if (!scope || scope !== toolScope() || !value || typeof value !== 'object')
    return;
  const row = value as Partial<ToolItem>;
  if (
    row.id == null ||
    !Number.isSafeInteger(row.revision) ||
    Number(row.revision) < 0
  )
    return;
  if (toolPreviews.size >= 100) toolPreviews.clear();
  toolPreviews.set(`${scope}\u0000${row.id}`, {
    id: String(row.id),
    revision: Number(row.revision),
    version: row.version,
    operationId: row.operationId,
  });
}
function toolWrite(params: ToolItem): ToolItem {
  if (params.id == null) return params;
  const scope = toolScope();
  const previous = scope
    ? toolPreviews.get(`${scope}\u0000${params.id}`)
    : undefined;
  const revision = params.revision ?? previous?.revision;
  if (!Number.isSafeInteger(revision) || Number(revision) < 0)
    throw new Error('请先读取工具及其版本，再保存修改');
  return { ...params, revision };
}

export async function createTool(params: ToolItem): Promise<unknown> {
  try {
    const scope = toolScope();
    const response = await http.post(`/tool/create-tool`, toolWrite(params));
    if (scope !== toolScope())
      throw new Error('工具保存响应所属会话或空间已变化');
    rememberTool(response, scope);
    message.success('操作成功');
    return response as unknown as ToolItem;
  } catch (error: unknown) {
    const errorMessage = (error as Error)?.message;
    message.error(errorMessage);
    throw error;
  }
}
// 暂存
export async function temporaryTool(params: ToolItem): Promise<ToolItem> {
  try {
    const scope = toolScope();
    const response = await http.post(`/tool/temporary-tool`, toolWrite(params));
    if (scope !== toolScope())
      throw new Error('工具暂存响应所属会话或空间已变化');
    rememberTool(response, scope);
    message.success('操作成功');
    return response as unknown as ToolItem;
  } catch (error: unknown) {
    const errorMessage = (error as Error)?.message;
    message.error(errorMessage);
    throw error;
  }
}

export async function updateTool(params: ToolItem): Promise<unknown> {
  try {
    const scope = toolScope();
    const response = await http.put(`/tool/update-tool`, toolWrite(params));
    if (scope !== toolScope())
      throw new Error('工具更新响应所属会话或空间已变化');
    rememberTool(response, scope);
    message.success('操作成功');
    return response as unknown;
  } catch (error: unknown) {
    const errorMessage = (error as Error)?.message;
    message.error(errorMessage);
    throw error;
  }
}

export async function deleteTool(
  tool: Pick<ToolItem, 'id' | 'revision'>
): Promise<unknown> {
  if (
    tool?.id == null ||
    !Number.isSafeInteger(tool.revision) ||
    Number(tool.revision) < 0
  )
    throw new Error('请先读取工具及其版本，再执行删除');
  const scope = toolScope();
  if (!scope) throw new Error('请先登录再删除工具');
  const result = await http.delete('/tool/delete-tool', {
    params: { id: tool.id, revision: tool.revision },
  });
  if (scope !== toolScope())
    throw new Error('工具删除响应所属会话或空间已变化');
  toolPreviews.delete(`${scope}\u0000${tool.id}`);
  return result;
}

export async function getToolDetail(params: {
  id: string;
  temporary?: boolean;
}): Promise<ToolItem> {
  const scope = toolScope();
  const result = await http.get<ToolItem, ToolItem>('/tool/detail', { params });
  if (scope !== toolScope())
    throw new Error('工具详情响应所属会话或空间已变化');
  rememberTool(result, scope);
  return result;
}

export async function debugTool(
  params: DebugToolParams,
  requestKey: string,
  readVersion?: Pick<ToolItem, 'id' | 'revision' | 'version' | 'operationId'>
): Promise<unknown> {
  const scope = toolScope();
  if (!scope) throw new Error('请先登录再调试工具');
  let preview = toolPreviews.get(`${scope}\u0000${params.id}`);
  if (readVersion) {
    if (
      String(readVersion.id) !== String(params.id) ||
      !Number.isSafeInteger(readVersion.revision) ||
      Number(readVersion.revision) < 0
    )
      throw new Error('请先读取当前工具及其准确版本，再调试');
    preview = {
      id: String(readVersion.id),
      revision: Number(readVersion.revision),
      version: readVersion.version,
      operationId: readVersion.operationId,
    };
  }
  if (!preview) throw new Error('请先保存或读取当前工具版本，再调试');
  if (!/^[A-Za-z0-9_-]{8,128}$/.test(requestKey || ''))
    throw new Error('缺少本次调试请求标识');
  const body = {
    id: preview.id,
    revision: preview.revision,
    version: preview.version,
    operationId: preview.operationId,
    name: params.name,
    description: params.description,
    endPoint: params.endPoint,
    method: params.method,
    creationMethod: params.creationMethod,
    webSchema: params.webSchema,
  };
  const result = await http.post('/tool/debug-tool', body, {
    headers: { 'X-PaiFlow-Request-Key': requestKey },
  });
  if (scope !== toolScope())
    throw new Error('工具调试响应所属会话或空间已变化');
  return result;
}

export async function listTools(params: {
  content?: string;
  status?: number;
  pageNo: number;
  pageSize: number;
}): Promise<PageData<ToolItem>> {
  return await http.get(`/tool/list-tools`, { params, responseType: 'json' });
}

export async function getToolDefaultIcon(): Promise<unknown> {
  return await http.get(`/tool/get-tool-default-icon`);
}

export async function listToolSquare(params: {
  page: number;
  pageSize: number;
  orderFlag: number;
}): Promise<PageData<ToolItem>> {
  return await http.post('/tool/list-tool-square', params);
}

export async function getMcpServerList(): Promise<unknown> {
  return await http.get('/workflow/get-mcp-server-list-locally');
}

export async function getServerToolDetailAPI(
  serverId: string
): Promise<MCPToolDetail> {
  return await http.get(
    `/workflow/get-server-tool-detail-locally?serverId=${serverId}`
  );
}

export async function debugServerToolAPI(
  params: {
    mcpServerId: string | null;
    mcpServerUrl: string;
    toolName: string;
    toolId: string;
    toolArgs: Record<string, unknown>;
  },
  requestKey: string
): Promise<{ content: { text: string }[] }> {
  // 同一次调试由中心记录；失败不自动重发。调用方主动回读可复用该编号。
  return await http.post('/workflow/debug-server-tool', params, {
    headers: { 'X-PaiFlow-Request-Key': requestKey },
  });
}

//获取插件版本列表
export async function getToolVersionList(toolId: string): Promise<
  {
    id: string;
    version?: string;
    createTime?: string;
  }[]
> {
  return await http.get(`/tool/get-tool-version?toolId=${toolId}`);
}

//获取插件最新版本信息
export async function getToolLatestVersion(
  toolIds: string[]
): Promise<unknown> {
  return await http.get(`/tool/get-tool-latest-version?toolIds=${toolIds}`);
}

export async function toolFeedback(params: {
  remark: string;
  toolId?: string;
  name?: string;
}): Promise<unknown> {
  try {
    const response = await http.post('/tool/feedback', params);
    message.success('操作成功');
    return response as unknown;
  } catch (error: unknown) {
    const errorMessage = (error as Error)?.message;
    message.error(errorMessage);
    throw error;
  }
}

// 用户安装插件（如果是OAuth会触发授权）
export const installPlugin = async (
  infoId: number,
  redirectUri: string
): Promise<PluginAuthorizationHandle> => {
  const valid = pluginAuthorizationScopeGuard();
  const captured = toolScope();
  if (
    !captured ||
    !Number.isSafeInteger(infoId) ||
    infoId < 1 ||
    redirectUri !== '/plugin/create'
  )
    throw new Error('原插件授权需要当前中心工具和固定返回路径');
  const tool = await getToolDetail({ id: String(infoId) });
  if (!valid() || captured !== toolScope())
    throw new Error('插件授权工具详情所属空间已变化');
  return preparePluginAuthorization(tool, redirectUri);
};
