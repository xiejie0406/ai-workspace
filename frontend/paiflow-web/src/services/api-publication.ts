import http from '@/utils/http';
import {
  captureConversationScope,
  requireConversationScope,
} from '@/utils/conversation-application';

/** 固定版本选择来自先前API准备回读；旧Tenant AppKey/AppSecret不再由读取接口披露。 */
export type LegacyApiSelection = Readonly<{
  botId: string;
  appId: string;
  preparationId: string;
  applicationRevision: number;
  workflowVersionId: number;
}>;
export async function readLegacyApiInfo(botId: string): Promise<unknown> {
  const scope = captureConversationScope();
  const result = await http.get(
    `/publish-api/get-bot-api-info?botId=${encodeURIComponent(botId)}`
  );
  requireConversationScope(scope);
  return result;
}
export async function createLegacyApi(
  params: LegacyApiSelection
): Promise<unknown> {
  if (
    !params ||
    !params.appId ||
    !params.botId ||
    !/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(
      params.preparationId
    ) ||
    !Number.isSafeInteger(params.applicationRevision) ||
    params.applicationRevision < 0 ||
    !Number.isSafeInteger(params.workflowVersionId) ||
    params.workflowVersionId < 1
  )
    throw new Error('须明确选择先前回读的准确应用、发布准备及固定版本');
  const scope = captureConversationScope();
  const body = {
    botId: params.botId,
    appId: params.appId,
    preparationId: params.preparationId,
    applicationRevision: params.applicationRevision,
    workflowVersionId: params.workflowVersionId,
  };
  const result = await http.post<
    unknown,
    { state?: unknown; channel?: unknown }
  >('/publish-api/create-bot-api', body);
  requireConversationScope(scope);
  if (result?.state !== 'ACTIVE' || result?.channel !== 'API')
    throw new Error('中心尚未确认此固定API渠道登记生效');
  return result;
}
