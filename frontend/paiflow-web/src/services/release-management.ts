/** ## release-management module */
import http from '../utils/http';
import useSpaceStore from '@/store/space-store';
import { PublicationPreparationTransport } from '@/utils/publication-preparation';

const preparations = new PublicationPreparationTransport();
function synchronizePreparationScope(): string | null {
  const token = localStorage.getItem('accessToken');
  const space = useSpaceStore.getState();
  const scope = token ? `${token}\u0000${space.spaceType}\u0000${space.enterpriseId || ''}\u0000${space.spaceId || ''}` : null;
  preparations.setScope(scope);
  return scope;
}

/** ## get agent detail */
export const getAgentDetail = async (botId: number): Promise<unknown> => {
  return await http.get(`/publish/bots/${botId}`);
};

/** ## get agent publish status */
export const getAgentPublishStatus = async (
  botId: number
): Promise<unknown> => {
  return await http.get(`/publish/bots/${botId}/status`);
};

/** ## 发布类型枚举 */
export type PublishType = 'MARKET' | 'API' | 'MCP' | 'WECHAT' | 'FEISHU';

/** ## 发布动作枚举 */
export type PublishAction = 'PUBLISH' | 'OFFLINE';

/** ## 市场发布数据 */
export interface MarketPublishData {
  preparationId?: string;
  allowCopy?: boolean;
  category?: string;
  tags?: string[];
  visibility?: 'PUBLIC' | 'PRIVATE';
  reason?: string;
}

/** ## MCP发布数据 */
export interface MCPPublishData {
  serverName?: string;
  description?: string;
  content?: string;
  icon?: string;
  args?: string;
  reason?: string;
}

/** ## 微信发布数据 */
export interface WechatPublishData {
  appId: string;
  redirectUrl?: string;
  menuConfig?: string;
  reason?: string;
}

/** ## 飞书发布数据 */
export interface FeishuPublishData {
  appId: string;
  appSecret?: string;
  reason?: string;
}

/** ## API发布数据 */
export interface APIPublishData {
  preparationId?: string;
  apiName?: string;
  description?: string;
  rateLimitPerMinute?: number;
  enableAuth?: boolean;
  authType?: string;
  allowedOrigins?: string[];
  reason?: string;
}

/** ## 发布数据联合类型 */
export type PublishData =
  | MarketPublishData
  | MCPPublishData
  | WechatPublishData
  | FeishuPublishData
  | APIPublishData;

/** ## 发布请求参数 */
export interface PublishRequest {
  publishType: PublishType;
  action: PublishAction;
  publishData: PublishData;
}

/** ## Release agents to different platform
 * @param botId Agent ID -- url use
 * @param params 发布请求参数
 * @returns Release agent response
 */
export const handleAgentStatus = async (
  botId: number,
  params: PublishRequest
): Promise<void> => {
  const scope = synchronizePreparationScope();
  let request = params;
  if (params.action === 'PUBLISH' && ['API', 'MARKET'].includes(params.publishType)) {
    const data = params.publishData as MarketPublishData | APIPublishData;
    const preparationId = preparations.preparePublish(botId, params.publishType, data.preparationId);
    if (params.publishType === 'API') {
      const api = data as APIPublishData;
      if (api.enableAuth !== true || api.authType !== 'X-PaiFlow-API-Key') throw new Error('API发布必须启用X-PaiFlow-API-Key认证');
    }
    request = { ...params, publishData: { ...data, preparationId } };
  }
  const result = await http.post<void, void>(`/publish/bots/${botId}`, request);
  if (synchronizePreparationScope() !== scope) throw new Error('登录或空间已变化，请重新读取发布结果');
  preparations.completed(botId, params.publishType);
  return result;
};

/** ## Agent input parameter type */
export interface AgentInputParam {
  name: string;
  schema: {
    type: string;
    default?: string;
  };
  fileType?: string;
  allowedFileType?: string[];
}

/** ## get Agent input parameters */
// export const getAgentInputParams = async (
//   botId: number
// ): Promise<AgentInputParam[]> => {
//   return (await http.get<AgentInputParam[]>(
//     `/publish/mcp/${botId}/inputs`
//   )) as unknown as AgentInputParam[];
// };

/** ## get Agent time series data */
export const getAgentTimeSeriesData = async (botId: number): Promise<void> => {
  return await http.get(`/publish/bots/${botId}/timeseries`);
};

/** ## get Agent summary data */
export const getAgentSummaryData = async (botId: number): Promise<void> => {
  return await http.get(`/publish/bots/${botId}/summary`);
};

/** ## get Agent preparation data
 * @param botId Agent ID -- url use
 * @param type Publish type -- 'MARKET', 'API', 'MCP', 'WECHAT', 'FEISHU'
 * @returns Agent preparation data
 */
export const getPreparationData = async (
  botId: number,
  type = 'MARKET'
): Promise<unknown> => {
  synchronizePreparationScope();
  const ticket = ['API', 'MARKET'].includes(type) ? preparations.begin(botId, type) : null;
  const result: unknown = await http.get(`/publish/bots/${botId}/prepare?type=${encodeURIComponent(type)}`);
  synchronizePreparationScope();
  if (ticket) preparations.commit(ticket, result);
  return result;
};

/** ## bind Wechat */
export const bindWechat = async (
  botId: number,
  appid: string
): Promise<void> => {
  return await http.post(`/publish/bots/${botId}/bind-wechat`, { appid });
};
