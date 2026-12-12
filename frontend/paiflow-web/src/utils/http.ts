/*
 * @Author: snoopyYang
 * @Date: 2025-09-23 10:07:18
 * @LastEditors: snoopyYang
 * @LastEditTime: 2025-09-23 10:07:29
 * @Description: http请求工具
 */
import axios from 'axios';
import { OwnedFileTransport } from './owned-files';
import { nodeDebugProtocolRoute, nodeDebugCancelRoute } from './node-debug-run';
import type { PlatformRequestConfig } from '@/services/platform-auth';
import qs from 'qs';
import { message } from 'antd';
import packageJson from '../../package.json';
import { zh } from '@/locales/zh';
import { en } from '@/locales/en';
import i18n from '@/locales/i18n';
import eventBus from '@/utils/event-bus';
import useSpaceStore from '@/store/space-store';
import type {
  AxiosRequestConfig,
  InternalAxiosRequestConfig,
  AxiosResponse,
  AxiosError,
} from 'axios';
import type { ResponseResult } from '@/types/global';
import { handleLoginRedirect } from './auth';
import {
  WorkflowRevisionTransport,
  type WorkflowRevisionTicket,
} from './workflow-revision';

export interface NodeDebugCancelContext {
  token: string;
  spaceId: string;
  spaceType: string;
  enterpriseId: string;
}
export type NodeDebugHttpConfig = AxiosRequestConfig & {
  paiflowNodeDebug: true;
  paiflowCancelContext?: NodeDebugCancelContext;
};
function nodeDebugConfig(
  config: AxiosRequestConfig
): NodeDebugHttpConfig | null {
  const explicit = config as Partial<NodeDebugHttpConfig>;
  if (!explicit.paiflowNodeDebug && !explicit.paiflowCancelContext) return null;
  if (
    explicit.paiflowNodeDebug !== true ||
    !nodeDebugProtocolRoute(config.method, config.url) ||
    (config.baseURL || baseURL).replace(/\/+$/, '') !==
      baseURL.replace(/\/+$/, '') ||
    (config as PlatformRequestConfig).platformResponse
  )
    throw new Error('异步节点调试协议仅用于精确中心路由');
  if (
    explicit.paiflowCancelContext &&
    (!nodeDebugCancelRoute(config.method, config.url) ||
      !explicit.paiflowCancelContext.token ||
      localStorage.getItem('accessToken') !==
        explicit.paiflowCancelContext.token)
  )
    throw new Error('平台登录已变化，旧调试取消须由中心核对');
  return explicit as NodeDebugHttpConfig;
}

const ownedFiles = new OwnedFileTransport(
  () => {
    const state = useSpaceStore.getState();
    const token = localStorage.getItem('accessToken') || '';
    return {
      key: `${token}\u0000${state.spaceType}\u0000${state.enterpriseId}\u0000${state.spaceId}`,
      authorization: `Bearer ${token}`,
      spaceId: state.spaceId,
      center: baseURL,
    };
  },
  async (id, scope) => {
    const url = new URL(
      `${scope.center.replace(/\/$/, '')}/files/${id}/content`,
      window.location.origin
    );
    if (
      !['http:', 'https:'].includes(url.protocol) ||
      url.username ||
      url.password
    )
      throw new Error('中心文件读取地址无效');
    const response = await fetch(url, {
      headers: {
        Authorization: scope.authorization,
        ...(scope.spaceId ? { 'space-id': scope.spaceId } : {}),
      },
      redirect: 'error',
    });
    if (
      !response.ok ||
      response.headers.get('content-disposition') !== 'attachment'
    )
      throw new Error('文件读取未获授权或对象尚未就绪');
    const blob = await response.blob();
    if (blob.size > 20 * 1024 * 1024) throw new Error('文件显示超过20MiB');
    return blob;
  },
  blob => URL.createObjectURL(blob),
  url => URL.revokeObjectURL(url)
);
const ownedFileTickets = new WeakMap<
  object,
  ReturnType<OwnedFileTransport['ticket']>
>();
export function normalizeOwnedFileRequest<T>(value: T): T {
  return ownedFiles.normalize(value) as T;
}
export async function hydrateOwnedFiles<T>(value: T): Promise<T> {
  return (await ownedFiles.hydrate(value)) as T;
}

const workflowRevisions = new WorkflowRevisionTransport();
const workflowTickets = new WeakMap<object, WorkflowRevisionTicket>();
const synchronizeWorkflowScope = (): void => {
  const space = useSpaceStore.getState();
  const token = localStorage.getItem('accessToken');
  workflowRevisions.setScope(
    token
      ? `${token}\u0000${space.spaceType}\u0000${space.enterpriseId || ''}`
      : null,
    space.spaceId || ''
  );
};

/**
 * 获取后端需要的语言代码
 * @returns 语言代码
 */
export const getLanguageCode = (): string => {
  const lang = i18n.language || 'zh';

  // 返回Accept-Language标准格式
  if (lang.toLowerCase().startsWith('zh')) {
    return 'zh-CN';
  } else if (lang.toLowerCase().startsWith('en')) {
    return 'en-US';
  }

  return lang;
};

const localeConfig: {
  [key: string]: Record<string, string>;
} = {
  zh: zh,
  en: en,
} as unknown as {
  [key: string]: Record<string, string>;
};

const getRuntimeBaseURL = (): string | undefined => {
  if (typeof window === 'undefined') {
    return undefined;
  }
  return window.__APP_CONFIG__?.BASE_URL;
};

/**
 * 带请求头的文件下载函数 -- a标签使用
 * @param url 下载地址
 * @param filename 文件名
 * @param extraHeaders 额外的请求头
 */
export const downloadFileWithHeaders = (
  url: string,
  filename: string,
  extraHeaders: Record<string, string> = {}
): void => {
  const xhr = new XMLHttpRequest();
  xhr.open('GET', url, true);

  // 添加space-id
  const spaceId = useSpaceStore.getState().spaceId;
  if (spaceId) {
    xhr.setRequestHeader('space-id', spaceId);
  }

  const accessToken = localStorage.getItem('accessToken');
  if (accessToken) {
    xhr.setRequestHeader('Authorization', `Bearer ${accessToken}`);
  }

  // 添加enterprise-id (如果是团队空间)
  const spaceType = useSpaceStore.getState().spaceType;
  if (spaceType === 'team') {
    const enterpriseId = useSpaceStore.getState().enterpriseId;
    if (enterpriseId) {
      xhr.setRequestHeader('enterprise-id', enterpriseId);
    }
  }

  // 添加额外请求头
  Object.entries(extraHeaders).forEach(([key, value]) => {
    xhr.setRequestHeader(key, value);
  });

  // 设置响应类型为blob
  xhr.responseType = 'blob';

  // 加载完成处理
  xhr.onload = function (): void {
    if (xhr.status === 200) {
      // 平台认证过滤器可用HTTP 200返回错误JSON；原工作流YAML出口不接受此类附件。
      if (
        /\/workflow\/export\/[^/?#]+\/?(?:[?#].*)?$/.test(url) &&
        (xhr.getResponseHeader('Content-Type') || '')
          .toLowerCase()
          .includes('application/json')
      ) {
        message.error('下载失败：请检查登录状态或工作流访问权限。');
        return;
      }
      // 创建临时URL和a标签触发下载
      const blob = xhr.response;
      const blobUrl = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = blobUrl;
      link.download = filename;
      document.body.appendChild(link);
      link.click();

      // 清理
      document.body.removeChild(link);
      URL.revokeObjectURL(blobUrl);
    } else {
      message.error(`下载失败: ${xhr.statusText}`);
    }
  };

  // 错误处理
  xhr.onerror = function (): void {
    message.error(`网络错误: ${xhr.statusText}`);
  };

  // 发送请求
  xhr.send();
};

/**
 * 跳转到登录页
 */
export const jumpToLogin = (): void => {
  workflowRevisions.clear();
  handleLoginRedirect();
  // eventBus.emit('openLoginModal');
};

/**
 * 初始化服务器返回错误信息
 * @param error 服务器返回错误信息
 * @returns 封装后错误信息
 */
export const initServerError = (
  error: AxiosError
): { code: number; message: string } => {
  const { response, request } = error;
  const currentLang = getLanguageCode();
  if (request?.status === 0) {
    return {
      code: 100,
      message:
        localeConfig?.[currentLang]?.serverWrong || '服务器开小差了~稍后再试',
    };
  }
  // 判断如果是401错误 直接跳转至登录页
  if (response?.status === 401) {
    jumpToLogin();
    return {
      code: 101,
      message: '尚未登录，请重新登录',
    };
  }
  return {
    code: 100,
    message:
      localeConfig?.[currentLang]?.serverWrong || '服务器开小差了~稍后再试',
  };
};
/**
 * 处理各种业务错误
 * @param response 响应对象
 * @param result 响应结果
 * @returns 返回结果
 */
export const initBusinessError = (
  response: AxiosResponse,
  result: ResponseResult
) => {
  if (result?.code !== 0) {
    message.error(
      result?.message ||
        (result as ResponseResult & { msg?: string })?.msg ||
        result?.desc
    );
  }
  // 添加套餐用量耗尽处理
  if ([11120].includes(result.code)) {
    eventBus.emit('showUsageExhausted', {
      message: result.message || result?.desc,
    });
  }
  if ([401, 80000, 90000].includes(result.code)) {
    workflowRevisions.clear();
    useSpaceStore.setState({
      spaceId: '',
      spaceType: 'personal',
      spaceName: '',
      enterpriseId: '',
    });
    // 登陆异常
    if (!specialRouter.includes(window.location.pathname)) {
      jumpToLogin();
    }
    if (
      response.config.url &&
      specialRequestUrl.includes(response.config.url)
    ) {
      jumpToLogin();
    }
  }
  if (
    [80001, 80004].includes(result.code) ||
    result.message === '空间不存在' ||
    result?.desc === '空间不存在'
  ) {
    message.error(result?.desc || '获取信息失败', 3, () => {
      window.location.href = '/space/agent';
    });
  }
  // 星火注销
  if (result.code === 99900 && window.location.pathname !== '/spark') {
    window.location.href = '/spark';
  }
  // 永久封禁
  if (result.code === 10004 && window.location.pathname !== '/ban') {
    window.location.href = '/ban';
  }

  // 24小时封禁
  if (result.code === 10003) {
    message.error(result?.desc || '获取信息失败', 5, () => {
      window.location.href = '/spark';
    });
  }

  // ban页面中的特殊处理，业务上需要code码，直接返回result
  if (window.location.pathname === '/ban') {
    return result;
  }
  //这里要reject出去，不然直接返回result跟正常情况下返回的result.data不一致
  return Promise.reject(result);
};

/**
 * 获取cookie
 * @param cookieName  cookie名称
 * @returns cookie值
 */
export function getCookie(cookieName: string): string {
  const name = cookieName + '=';
  const decodedCookie: string = decodeURIComponent(document.cookie);
  const cookieArray: string[] = decodedCookie.split(';');
  for (let i = 0; i < cookieArray.length; i++) {
    let cookie: string = cookieArray[i] || '';
    while (cookie.charAt(0) === ' ') {
      cookie = cookie.substring(1);
    }
    if (cookie.indexOf(name) === 0) {
      return cookie.substring(name.length, cookie.length);
    }
  }

  return '';
}

/**
 * 获取请求key
 * @param config 请求配置
 * @returns 请求key
 * @returns
 */
const generateReqKey = (config: AxiosRequestConfig): string => {
  const { method, url, params, data } = config;
  return [method, url, qs.stringify(params), qs.stringify(data)].join('&');
};

/**
 * 添加请求
 * @param config 请求配置
 */
const addPendingRequest = (config: InternalAxiosRequestConfig): void => {
  const requestKey = generateReqKey(config);
  config.cancelToken =
    config.cancelToken ||
    new axios.CancelToken(cancel => {
      if (!pendingRequest.has(requestKey)) {
        pendingRequest.set(requestKey, cancel);
      }
    });
};

/**
 * 移除请求
 * @param config 请求配置
 */
const removePendingRequest = (config?: AxiosRequestConfig): void => {
  if (!config) {
    return;
  }
  const requestKey = generateReqKey(config);
  if (pendingRequest.has(requestKey)) {
    const cancelToken = pendingRequest.get(requestKey);
    cancelToken(requestKey);
    pendingRequest.delete(requestKey);
  }
};

// 超时时间30s
axios.defaults.timeout = 30000;
// Ajax请求
axios.defaults.headers.common['X-Requested-With'] = 'XMLHttpRequest';
axios.defaults.headers.common['Content-Type'] = 'application/json';
axios.defaults.headers.common['web-v'] = packageJson?.version ?? '0.0.1';

// 设置初始语言头部
axios.defaults.headers.common['Accept-Language'] = getLanguageCode();

// 监听语言变化，更新请求头
i18n.on('languageChanged', () => {
  axios.defaults.headers.common['Accept-Language'] = getLanguageCode();
});

const pendingRequest = new Map(); // 请求对象
// 空间和跨标签会话切换立即失效；同标签令牌变化在每次请求/响应前核对。
if (typeof useSpaceStore.subscribe === 'function') {
  useSpaceStore.subscribe((current, previous) => {
    if (
      current.spaceId !== previous.spaceId ||
      current.spaceType !== previous.spaceType ||
      current.enterpriseId !== previous.enterpriseId
    ) {
      workflowRevisions.clear();
      ownedFiles.invalidate();
    }
  });
}
if (typeof window !== 'undefined') {
  window.addEventListener?.('storage', event => {
    if (event.key === 'accessToken' || event.key === null) {
      workflowRevisions.clear();
      ownedFiles.invalidate();
    }
  });
}
const specialRouter = ['/home'];
const specialRequestUrl = [
  '/iflygpt-longcontext/document-operation/web/get-process',
  // NOTE: 首页需要唤起登录弹窗的接口
  '/u/chat-list/v1/create-chat-list',
  '/bot/favorite/create',
  '/agent/getShareKey',
];

// 请求拦截器
axios.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    removePendingRequest(config); // 检查是否存在重复请求，若存在则取消已发的请求
    addPendingRequest(config); // 把当前请求信息添加到pendingRequest对象中
    const nodeProtocol = nodeDebugConfig(config);
    const fixedCancel = nodeProtocol?.paiflowCancelContext;
    config.headers = config.headers || {};
    config.headers.clientType = '11'; //手动设置clientType getCookie("clientType")拿到的和星火一样
    config.headers.Channel = getCookie('channel');
    if (
      (fixedCancel?.spaceType || useSpaceStore.getState().spaceType) === 'team'
    ) {
      config.headers['enterprise-id'] =
        fixedCancel?.enterpriseId ?? useSpaceStore.getState().enterpriseId;
    } else if (fixedCancel) delete config.headers['enterprise-id'];
    config.headers['space-id'] =
      fixedCancel?.spaceId ?? useSpaceStore.getState().spaceId;
    config.headers.clientType = '11'; //手动设置clientType
    config.headers.Channel = getCookie('channel');
    // 若依通过Redis会话续期；原Casdoor refreshToken不再参与认证。
    const latestAccessToken = localStorage.getItem('accessToken');
    if (latestAccessToken) {
      config.headers['Authorization'] = 'Bearer ' + latestAccessToken;
    }
    // 确保每个请求都使用最新的语言设置
    config.headers['Accept-Language'] = getLanguageCode();

    config.data = ownedFiles.normalize(config.data);
    ownedFileTickets.set(config, ownedFiles.ticket());
    synchronizeWorkflowScope();
    const revisionTicket = workflowRevisions.prepare(
      config,
      baseURL,
      window.location.origin
    );
    if (revisionTicket) workflowTickets.set(config, revisionTicket);

    return config;
  },
  (error: AxiosError) => Promise.reject(error)
);

// 响应拦截器即异常处理
axios.interceptors.response.use(
  (response: AxiosResponse) => {
    removePendingRequest(response.config); // 从pendingRequest对象中移除请求
    const scopeTicket = ownedFileTickets.get(response.config);
    ownedFileTickets.delete(response.config);
    const result: ResponseResult<typeof response.data.data> = response.data;
    if (response.config && response.config.responseType === 'blob') {
      return response;
    }
    if ((response.config as PlatformRequestConfig).platformResponse) {
      if (result?.code !== 200) return initBusinessError(response, result);
      if (response.config.url === '/logout') workflowRevisions.clear();
      return result;
    }
    const nodeProtocol = nodeDebugConfig(response.config);
    if (
      scopeTicket &&
      !ownedFiles.accepts(scopeTicket) &&
      !nodeProtocol?.paiflowCancelContext
    )
      return Promise.reject({
        code: 409,
        message: '登录或空间已变化，请重新打开资源',
      });
    // 202只保留排队协议，25000保留真实失败；普通接口仍按原0成功规则处理。
    if (
      nodeProtocol &&
      typeof result?.code === 'number' &&
      [0, 202, 25000].includes(result.code)
    ) {
      workflowTickets.delete(response.config);
      return result;
    }
    if (result?.code !== 0) {
      return initBusinessError(response, result); //处理各种业务错误
    }
    synchronizeWorkflowScope();
    const deliver = workflowRevisions.accept(
      workflowTickets.get(response.config),
      result,
      response.headers
    );
    workflowTickets.delete(response.config);
    if (!deliver)
      return Promise.reject({
        code: 409,
        message: '编辑对象或版本已变化，请重新打开详情',
        desc: '编辑对象或版本已变化，请重新打开详情',
      });
    return ownedFiles.needsHydration(result.data)
      ? ownedFiles.hydrate(result.data)
      : result.data;
  },
  (err: AxiosError) => {
    if (err.config) {
      workflowTickets.delete(err.config);
      ownedFileTickets.delete(err.config);
    }
    removePendingRequest(err.config || {}); // 从pendingRequest对象中移除请求
    if (axios.isCancel(err)) {
      // eslint-disable-next-line no-console
      console.warn(`已取消的重复请求：${err.message}`);
    }
    return Promise.reject(initServerError(err)); //处理服务器错误如400，401，404等
  }
);

// 保留原BASE_URL配置入口，默认指向中心兼容层，禁止回退到原私网服务。
const getBaseURL = (): string => {
  return (
    getRuntimeBaseURL() ||
    import.meta.env.CONSOLE_API_URL ||
    import.meta.env.VITE_BASE_URL ||
    '/paiflow/legacy'
  );
};

export const baseURL = getBaseURL();

axios.defaults.baseURL = baseURL;
export default axios;
