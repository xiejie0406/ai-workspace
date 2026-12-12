import http from '../utils/http';
import { objectToQueryString } from '@/utils';
import { SpaceItem } from '@/types/space';
import useSpaceStore from '@/store/space-store';
import { v4 as uuid } from 'uuid';

export type SpaceDeletionRead = Readonly<{
  readId: string;
  spaceId: string;
  revision: number;
}>;
type DeletionScope = {
  scope: string;
  generation: number;
  sendKey?: string;
  challengeId?: string;
  attempt?: { code: string; key: string };
};
const deletionReads = new WeakMap<SpaceDeletionRead, DeletionScope>();
let deletionGeneration = 0;
let lastDeletionScope = '';
const deletionScope = (): string => {
  const state = useSpaceStore.getState();
  const scope = JSON.stringify([
    localStorage.getItem('accessToken') || '',
    state.spaceType,
    state.enterpriseId,
    state.spaceId,
  ]);
  if (scope !== lastDeletionScope) {
    lastDeletionScope = scope;
    deletionGeneration++;
  }
  return scope;
};
if (typeof useSpaceStore.subscribe === 'function') {
  useSpaceStore.subscribe((current, previous) => {
    if (
      current.spaceId !== previous.spaceId ||
      current.spaceType !== previous.spaceType ||
      current.enterpriseId !== previous.enterpriseId
    )
      deletionGeneration++;
  });
}
if (typeof window !== 'undefined') {
  window.addEventListener?.('storage', event => {
    if (event.key === 'accessToken' || event.key === null) deletionGeneration++;
  });
}
const deletionRead = (read: SpaceDeletionRead): DeletionScope => {
  const current = deletionScope();
  const record = deletionReads.get(read);
  if (
    !record ||
    record.scope !== current ||
    record.generation !== deletionGeneration ||
    read.spaceId !== String(useSpaceStore.getState().spaceId)
  )
    throw new Error('删除确认期间登录或空间已变化，请重新打开删除窗口');
  return record;
};
/** 删除窗口只消费这一次准确详情，不用后来的列表/详情为旧删除操作补取新revision。 */
export const readSpaceForDeletion = async (): Promise<SpaceDeletionRead> => {
  const scope = deletionScope();
  const generation = deletionGeneration;
  const selected = useSpaceStore.getState();
  if (!['personal', 'team'].includes(selected.spaceType) || !selected.spaceId)
    throw new Error('请先选择当前具名个人或团队空间');
  const detail = await http.get<
    { id: string | number; revision: number; userRole: number },
    { id: string | number; revision: number; userRole: number }
  >('/space/detail');
  if (
    deletionScope() !== scope ||
    deletionGeneration !== generation ||
    String(detail.id) !== String(selected.spaceId) ||
    !Number.isSafeInteger(detail.revision) ||
    detail.revision < 0 ||
    detail.userRole !== 1
  )
    throw new Error('空间所有者、版本或登录已变化，请重新打开删除窗口');
  const read = Object.freeze({
    readId: uuid(),
    spaceId: String(detail.id),
    revision: detail.revision,
  });
  deletionReads.set(read, { scope, generation });
  return read;
};

//个人空间创建
export const personalSpaceCreate = (params: any) => {
  return http.post('/space/create-personal-space', params);
};

//获取个人全部空间
export const getAllSpace = (name?: string) => {
  const params = name ? { name } : {};
  return http.get('/space/personal-list', { params });
};

//访问空间
export const visitSpace = (params: any) => {
  return http.get(`/space/visit-space?spaceId=${params}`);
};

//最近访问列表
export const getRecentVisit = () => {
  return http.get('/space/recent-visit-list');
};

//我创建的空间
export const getMyCreateSpace = (name?: string) => {
  const params = name ? { name } : {};
  return http.get('/space/personal-self-list', { params });
};

//个人创建空间
export const createPersonalSpace = (params: any) => {
  return http.post('/space/create-personal-space', params);
};

// 编辑个人空间
export const updatePersonalSpace = (params: any) => {
  return http.post('/space/update-personal-space', params);
};

//个人空间删除
type SpaceDeletionParams = {
  spaceId: string;
  read: SpaceDeletionRead;
  mobile?: string;
  verifyCode: string;
};
const deleteSpaceForKind = (
  params: SpaceDeletionParams,
  kind: 'personal' | 'team'
): Promise<boolean> => {
  if (useSpaceStore.getState().spaceType !== kind)
    return Promise.reject(new Error('删除类型与当前准确空间不一致'));
  const record = deletionRead(params.read);
  if (params.spaceId !== params.read.spaceId || !record.challengeId)
    return Promise.reject(new Error('须先为本次准确空间版本发送验证码'));
  if (!/^[0-9]{4,10}$/.test(params.verifyCode))
    return Promise.reject(new Error('请输入有效验证码'));
  if (!record.attempt || record.attempt.code !== params.verifyCode)
    record.attempt = { code: params.verifyCode, key: uuid() };
  return http
    .delete<boolean, boolean>(
      kind === 'personal'
        ? '/space/delete-personal-space'
        : '/space/delete-corporate-space',
      {
        params: { spaceId: params.spaceId },
        headers: {
          'If-Match': `"${params.read.revision}"`,
          'X-PaiFlow-Request-Key': record.attempt.key,
        },
        data: {
          challengeId: record.challengeId,
          mobile: params.mobile,
          verifyCode: params.verifyCode,
        },
      }
    )
    .then(result => {
      deletionRead(params.read);
      if (result !== true) throw new Error('中心尚未确认空间已删除');
      deletionReads.delete(params.read);
      return result;
    });
};

export const deletePersonalSpace = (
  params: SpaceDeletionParams
): Promise<boolean> => deleteSpaceForKind(params, 'personal');

//删除空间发送验证码
export const deleteSpaceSendCode = async ({
  spaceId,
  read,
}: {
  spaceId: string;
  read: SpaceDeletionRead;
}): Promise<{ challengeId: string; state: string; expiresAt: string }> => {
  const record = deletionRead(read);
  if (spaceId !== read.spaceId)
    throw new Error('验证码目标与本次删除空间不一致');
  record.sendKey ||= uuid();
  const sent = await http.get<
    { challengeId: string; state: string; expiresAt: string },
    { challengeId: string; state: string; expiresAt: string }
  >('/space/send-message-code', {
    params: { spaceId },
    headers: {
      'If-Match': `"${read.revision}"`,
      'X-PaiFlow-Request-Key': record.sendKey,
    },
  });
  deletionRead(read);
  if (
    !sent ||
    !/^[0-9a-f-]{36}$/.test(sent.challengeId) ||
    !['SENT', 'VERIFIED'].includes(sent.state)
  )
    throw new Error('中心尚未确认验证码已发送');
  record.challengeId = sent.challengeId;
  record.sendKey = undefined;
  record.attempt = undefined;
  return sent;
};

// 空间创建，名称重复校验
export const checkSpaceName = (params: { name: string; id?: string }) => {
  return http.get('/space/check-name', { params });
};

// 空间详情
export const getSpaceDetail = () => {
  return http.get('/space/detail');
};

// 获取空间成员列表
export const getSpaceMemberList = (params: {
  nickname: string;
  pageNum: number; // 当前页码
  pageSize: number; // 每页条数
  role?: number; // 角色
}) => {
  return http.post('/space-user/page', params);
};

/**
 * 企业空间
 */
// 获取全部企业空间 /space/corporateList
export const getAllCorporateList = (params?: any): Promise<SpaceItem[]> => {
  return http.get('/space/corporate-list', { params });
};

// 获取我加入的企业空间
export const getJoinedCorporateList = (params?: any): Promise<SpaceItem[]> => {
  return http.get('/space/corporate-join-list', { params });
};

// 创建企业空间
export const createCorporateSpace = (params: any) => {
  return http.post('/space/create-corporate-space', params);
};

// 编辑企业空间
export const updateCorporateSpace = (params: any) => {
  return http.post('/space/update-corporate-space', params);
};

// 删除企业空间
export const deleteCorporateSpace = (
  params: SpaceDeletionParams
): Promise<boolean> => deleteSpaceForKind(params, 'team');

// 最近访问空间
export const getLastVisitSpace = () => {
  return http.get(`/space/get-last-visit-space`);
};

// 空间邀请搜索 /inviteRecord/spaceSearchUser
export const getSpaceSearchUser = (params: any) => {
  return http.get('/invite-record/space-search-user', { params });
};

export const getSpaceSearchUsername = (params: any) => {
  return http.get('/invite-record/space-search-username', { params });
};

//修改空间用户角色
export const updateUserRole = (params: { uid: number; role: number }) => {
  return http.post('/space-user/update-role', null, { params });
};

//删除空间用户角色
export const deleteUser = (params: { uid: number }) => {
  return http.delete(`/space-user/remove${objectToQueryString(params)}`);
};

// 离开空间
export const leaveSpace = () => {
  return http.post('/space-user/quit-space');
};

// 邀请进入空间 /inviteRecord/spaceInvite
export const spaceInvite = (params: any) => {
  return http.post('/invite-record/space-invite', params);
};

// 撤回邀请进入空间 /inviteRecord/revokeSpaceInvite
export const revokeSpaceInvite = (params: any) => {
  return http.post(
    `/invite-record/revoke-space-invite${objectToQueryString(params)}`
  );
};

// 空间邀请列表 /inviteRecord/spaceInviteList
export const getSpaceInviteList = (params: any) => {
  return http.post('/invite-record/space-invite-list', params);
};

// 申请加入企业空间 /applyRecord/joinEnterpriseSpace
export const joinEnterpriseSpace = (params: any) => {
  return http.post(
    `/apply-record/join-enterprise-space${objectToQueryString(params)}`
  );
};

// 同意申请加入企业空间 /applyRecord/agreeEnterpriseSpace
export const agreeEnterpriseSpace = (params: any) => {
  return http.post(
    `/apply-record/agree-enterprise-space${objectToQueryString(params)}`
  );
};

// 拒绝申请加入企业空间 /applyRecord/refuseEnterpriseSpace
export const refuseEnterpriseSpace = (params: any) => {
  return http.post(
    `/apply-record/refuse-enterprise-space${objectToQueryString(params)}`
  );
};

// 获取企业空间申请列表 /applyRecord/page
export const getApllyRecord = (params: any) => {
  return http.post('/apply-record/page', params);
};

// 查询企业空间所有成员(非所有者)
export const getEnterpriseSpaceMemberList = () => {
  return http.get('/space-user/list-space-member');
};

// 转让空间
export const transferSpace = (params: any) => {
  return http.post(`/space-user/transfer-space${objectToQueryString(params)}`);
};

// 获取空间用户限制
export const getSpaceUserLimit = () => {
  return http.get('/space-user/get-user-limit');
};

// 获取企业全部空间数量 /space/corporateCount
export const getCorporateCount = () => {
  return http.get('/space/corporate-count');
};
