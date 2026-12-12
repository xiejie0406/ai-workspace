import http from '@/utils/http';
import useSpaceStore from '@/store/space-store';

function keyCreationScope(): string | null {
  const token = localStorage.getItem('accessToken');
  const space = useSpaceStore.getState();
  return token
    ? `${token}\u0000${space.spaceType}\u0000${space.enterpriseId || ''}\u0000${space.spaceId || ''}`
    : null;
}

// 创建API Key
export async function createKey(params: {
  name: string;
  desc: string;
}): Promise<string> {
  const scope = keyCreationScope();
  if (!scope) throw new Error('请先登录再创建调用密钥');
  const result = await http.post<string, string>(
    '/xingchen-api/create/',
    undefined,
    { params }
  );
  if (scope !== keyCreationScope())
    throw new Error(
      '密钥创建响应所属会话或空间已变化，请回到原空间查看并按需撤销'
    );
  return result;
}

// 删除API Key
export async function deleteKey(params: {
  id?: string | number;
  keyId?: string | number;
  revision: number;
}) {
  const id = params?.keyId ?? params?.id;
  if (
    id == null ||
    !Number.isSafeInteger(params.revision) ||
    params.revision < 0
  ) {
    throw new Error('请先读取调用密钥及其版本，再执行撤销');
  }
  return http.post('/xingchen-api/delete', undefined, {
    params: { keyId: String(id), revision: params.revision },
  });
}

// 查询Key下的模型使用量
export async function getModelDetail(key) {
  return http.get(`/xingchen-api/getModelDetail?keyId=${key}`);
}

// 查询空间下的所有Key
export async function searchKeys(params) {
  return http.get(
    `/xingchen-api/search?pageSize=${params.pageSize}&page=${params.page}`
  );
}

// 更新API Key
export async function updateKey(params: {
  id?: string | number;
  keyId?: string | number;
  revision: number;
  name?: string;
  desc?: string;
  description?: string;
}) {
  const id = params?.keyId ?? params?.id;
  if (
    id == null ||
    !Number.isSafeInteger(params.revision) ||
    params.revision < 0
  ) {
    throw new Error('请先读取调用密钥及其版本，再执行修改');
  }
  return http.post('/xingchen-api/update', {
    keyId: String(id),
    revision: params.revision,
    name: params.name,
    desc: params.desc ?? params.description,
  });
}

//查询一个key的详情
export async function getKeyDetail(params) {
  return http.get(`/xingchen-api/detailsByKeyId?keyId=${params}`);
}

//发布相关
export async function createBot(params) {
  return http.post('/xingchen-api/bot/api/createV2', params);
}

//查询bot详情
export async function getBotInfo(params) {
  return http.post(`/xingchen-api/bot/api/infoV2?botId=${params}`);
}

//查询token余额
export async function getTokenLeft() {
  return http.get(`/xingchen-api/userAuth/getTokenLeft`);
}

//查询是否存在旧版本api
export async function hasOldApi(params) {
  return http.get(`/xingchen-api/bot/api/hasOldApi?botId=${params}`);
}

//查询key是否绑定bot
export async function searchBotApiInfoByKeyId(params) {
  return http.get(
    `/xingchen-api/bot/api/searchBotApiInfoByKeyId?keyId=${params}`
  );
}

//回去助手详情
export async function getBotInfoByBotId(params) {
  return http.get(`/xingchen-api/u/bot/v2/info?botId=${params}`);
}
