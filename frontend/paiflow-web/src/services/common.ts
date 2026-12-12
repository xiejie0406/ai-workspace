import { generateOwnedImage } from './image-generation';
import http from '@/utils/http';
import { assistRequest } from '@/utils/prompt-assist';
import { feedbackType } from '@/types/types-services';
import { AvatarType } from '@/types/resource';

export async function getCommonConfig(params: {
  category: string;
  code: string;
}): Promise<unknown> {
  return await http.get('/config-info/get-by-category-and-code', {
    params,
  });
}

export async function avatarImageGenerate(
  content: string,
  signal?: AbortSignal
): Promise<unknown> {
  return generateOwnedImage(content, signal);
}

export async function getConfigs(
  category: string,
  code = '1'
): Promise<AvatarType[]> {
  return await http.get(
    `/config-info/get-list-by-category?category=${category}&code=${code}`
  );
}

export async function getMessages(
  params: Record<string, string | number | boolean>
): Promise<unknown> {
  return await http.get('/monitor/overview', { params });
}

//获取版本list
export async function getVersionList(params: {
  flowId: string;
  size: number;
  current: number;
}): Promise<unknown> {
  return await http.get('/workflow/version/list', { params });
}
//还原版本
export async function restoreVersion(params: {
  flowId: string;
  id: string;
}): Promise<unknown> {
  return await http.post('/workflow/version/restore', params);
}
// 删除版本
export async function delVersion(id: string): Promise<unknown> {
  return await http.delete(`/workflow/version?id=${id}`);
}
//发布结果
export async function getPublicResult(params: {
  flowId: string;
  name: string;
}): Promise<unknown> {
  return await http.get('/workflow/version/publish-result', {
    params,
  });
}

export async function nextQuestionAdvice(data: {
  question: string;
}): Promise<unknown> {
  const receipt = assistRequest('next-question-advice', JSON.stringify(data));
  for (let attempt = 0; attempt < 120; attempt++) {
    if (!receipt.valid()) throw new Error('辅助请求空间或登录已变化');
    const result = (await http.post('/prompt/next-question-advice', data, {
      headers: receipt.headers,
    })) as unknown as { status: string; advice?: unknown[] };
    if (!receipt.valid()) throw new Error('辅助请求空间或登录已变化');
    if (result.status === 'completed') {
      receipt.complete();
      return result.advice;
    }
    if (result.status !== 'running') throw new Error('辅助建议运行状态无效');
    await new Promise(resolve => setTimeout(resolve, 1000));
  }
  throw new Error('辅助建议仍在运行，请重试回读相同请求');
}

export async function feedback(params: feedbackType): Promise<unknown> {
  return await http.post('/common/feedback', params);
}

export async function getModelConfigDetail(
  id: string,
  llmSource: string
): Promise<unknown> {
  return await http.get(`/llm/inter1?id=${id}&llmSource=${llmSource}`);
}

export async function getCustomModelConfigDetail(
  id: string,
  llmSource: string
): Promise<unknown> {
  return await http.get(
    `/llm/self-model-config?id=${id}&llmSource=${llmSource}`
  );
}

export async function getTags(flag: string): Promise<unknown> {
  return await http.get(`/config-info/tags?flag=${flag}`);
}

// 新增反馈
export async function createFeedback(data: {
  flowId: string | undefined;
  botId: string | undefined;
  sid: string | undefined;
  description: string | undefined;
  picUrl: string | undefined;
}): Promise<unknown> {
  return await http.post('/workflow/feedback', data);
}
// 获取反馈列表
export async function getFeedbackList(params: {
  flowId: string;
}): Promise<unknown> {
  return await http.get('/workflow/feedback-list', { params });
}
