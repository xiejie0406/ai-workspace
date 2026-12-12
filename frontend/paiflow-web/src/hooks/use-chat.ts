import useChatStore from '@/store/chat-store';
import { getLanguageCode, normalizeOwnedFileRequest } from '@/utils/http';
import { fetchEventSource } from '@microsoft/fetch-event-source';
import { useRef } from 'react';
import type { Option } from '@/types/chat';
import { useNavigate } from 'react-router-dom';
import { baseURL } from '@/utils/http';
import { message } from 'antd';
import {
  prepareConversationForm,
  conversationFormHeaders,
  completeConversationForm,
  acceptConversationFrame,
} from '@/utils/conversation-application';

// SSE 数据类型定义
interface SSEData {
  code?: number;
  sseId?: string;
  type?: string;
  choices?: Array<{
    delta?: {
      content?: string;
      reasoning_content?: string;
      tool_calls?: Array<{
        deskToolName: string;
      }>;
    };
  }>;
  end?: boolean;
  id?: number;
  workflow_step?: {
    progress?: string;
  };
  content?: string;
  option?: Option[];
  abort?: boolean | string;
  ignore?: boolean | string;
  error?: string | boolean;
  message?: string;
  reqId?: number;
  runState?: string;
  paused?: boolean;
  checkpoint?: unknown;
}

interface SSEEvent {
  data: string;
}
const ERROR_CODE = [10013, 10014, 10019];
const ERROR_TEXT =
  '抱歉,您这个问题我暂时无法回答,我抓紧学习一下,争取下次给您满意的答复。';

const useChat = () => {
  const controllerRef = useRef<AbortController>(new AbortController()); //sse请求控制器
  const sidRef = useRef<string>(''); //sid
  const reqIdRef = useRef<number>(0); //reqId
  const messageList = useChatStore(state => state.messageList); //消息列表
  const currentChatId = useChatStore(state => state.currentChatId); //当前聊天id
  const chatFileListNoReq = useChatStore(state => state.chatFileListNoReq); //文件列表
  const setStreamId = useChatStore(state => state.setStreamId); //对话流id
  const setAnswerPercent = useChatStore(state => state.setAnswerPercent); //进度条
  const setControllerRef = useChatStore(state => state.setControllerRef); //sse请求控制器
  const addMessage = useChatStore(state => state.addMessage); //添加消息
  const startStreamingMessage = useChatStore(
    state => state.startStreamingMessage
  ); //开始流式消息
  const updateStreamingMessage = useChatStore(
    state => state.updateStreamingMessage
  ); //更新流式消息
  const finishStreamingMessage = useChatStore(
    state => state.finishStreamingMessage
  ); //完成流式消息
  const clearStreamingMessage = useChatStore(
    state => state.clearStreamingMessage
  ); //清除流式消息
  const setCurrentToolName = useChatStore(state => state.setCurrentToolName); //当前调用工具名称
  const setTraceSource = useChatStore(state => state.setTraceSource); //溯源结果
  const setDeepThinkText = useChatStore(state => state.setDeepThinkText); //深度思考
  const setIsLoading = useChatStore(state => state.setIsLoading); //是否正在加载
  const setWorkflowOperation = useChatStore(
    state => state.setWorkflowOperation
  ); //工作流操作
  const setIsWorkflowOption = useChatStore(state => state.setIsWorkflowOption); //是否是选项
  const setWorkflowOption = useChatStore(state => state.setWorkflowOption); //工作流选项
  const navigate = useNavigate();
  /**
   *
   * @param url 接口url
   * @param form 表单数据
   * @param token 极验token
   */
  const fetchSSE = async (
    url: string,
    form: FormData,
    isnewchat: boolean = true
  ): Promise<void> => {
    let scopeHeaders: Record<string, string>;
    try {
      scopeHeaders = conversationFormHeaders(form);
    } catch (error) {
      setIsLoading(false);
      message.error((error as Error).message);
      return;
    }
    let ans: string = '';
    let nodeChat: boolean = false;
    let nodeChatContent: string = '';
    let ended = false;
    controllerRef.current.abort('切换到本次消息读取');
    const controller = new AbortController();
    controllerRef.current = controller;
    setControllerRef(controllerRef.current);
    const ownsConnection = (): boolean => {
      if (
        controllerRef.current !== controller ||
        useChatStore.getState().controllerRef !== controller
      )
        return false;
      try {
        conversationFormHeaders(form);
        return true;
      } catch {
        return false;
      }
    };
    const headerConfig = {
      'Accept-Language': getLanguageCode(),
      authorization: `Bearer ${localStorage.getItem('accessToken')}`,
      ...scopeHeaders,
    };
    if (isnewchat) {
      addMessage({
        id: Date.now(),
        message: (() => {
          try {
            const textValue = form.get('text')?.toString() || '{}';
            const parsed = JSON.parse(textValue);
            return parsed?.id || textValue;
          } catch {
            return form.get('text')?.toString() || '';
          }
        })(),
        updateTime: new Date().toISOString(),
        reqType: 'USER',
        chatFileList: chatFileListNoReq,
      });
    } else if (!isnewchat) {
      //删除最后一条回答
      const lastMessage = messageList[messageList.length - 1];
      if (lastMessage?.reqType === 'BOT') {
        messageList.pop();
      }
    }

    // 开始流式消息
    startStreamingMessage({
      id: Date.now() + 1, // 临时ID，完成后会被替换
      message: '',
      reqType: 'BOT',
      reqId: 0,
      updateTime: new Date().toISOString(),
    });
    fetchEventSource(url, {
      method: 'POST',
      body: form,
      headers: {
        ...headerConfig,
      },
      openWhenHidden: true,
      signal: controller.signal,
      async onopen(response: Response): Promise<void> {
        if (
          !response.ok ||
          !(response.headers.get('content-type') || '')
            .toLowerCase()
            .includes('text/event-stream')
        ) {
          throw new Error('聊天流未建立，请检查登录状态和固定应用版本。');
        }
        conversationFormHeaders(form);
      },
      onmessage(event: SSEEvent): void {
        try {
          conversationFormHeaders(form);
        } catch {
          controller.abort('登录或空间已变化');
          if (ownsConnection()) {
            clearStreamingMessage();
            setIsLoading(false);
          }
          return;
        }
        if (!ownsConnection()) return;
        const deCodedData: SSEData = JSON.parse(event.data);
        const checkpoint = acceptConversationFrame(form, deCodedData);
        if (checkpoint) {
          nodeChat = true;
          setWorkflowOperation(
            checkpoint.needReply ? ['abort'] : ['ignore', 'abort']
          );
          if (checkpoint.question.type === 'option') {
            setIsWorkflowOption(true);
            setWorkflowOption({
              content: checkpoint.question.content,
              option: (checkpoint.question.option || []).map(item => ({
                ...item,
                contentType: item.content_type,
              })),
            });
          }
          if (deCodedData.end && !ans) {
            ans = checkpoint.question.content;
            updateStreamingMessage(ans);
          }
        }

        const {
          code,
          sseId,
          type,
          choices,
          end,
          id,
          workflow_step,
          content,
          option,
          abort,
          ignore,
          error,
          reqId,
          runState,
        } = deCodedData;
        sseId && setStreamId(sseId);
        id && (sidRef.current = id.toString());
        reqId && (reqIdRef.current = reqId);
        if (type === 'start') {
          return;
        }
        setIsLoading(false);
        //工具  模型返回溯源结果
        if (
          choices?.[1]?.delta?.tool_calls &&
          choices[1].delta.tool_calls.length > 0
        ) {
          setCurrentToolName(
            choices[1].delta.tool_calls[0]?.deskToolName || ''
          );
          setTraceSource(JSON.stringify(choices[1].delta.tool_calls));
          // 溯源结果更新时，也要更新流式消息
          updateStreamingMessage(ans);
        }
        // x1思考链
        if (choices?.[0]?.delta?.reasoning_content) {
          setDeepThinkText(choices?.[0]?.delta?.reasoning_content);
          updateStreamingMessage(ans);
          return;
        }
        //进度条
        if (workflow_step?.progress) {
          const percent = Math.floor(parseFloat(workflow_step?.progress) * 100);
          if (!Number.isNaN(percent)) {
            setAnswerPercent(percent);
            if (percent >= 100) {
              setAnswerPercent(0);
            }
          }
        }
        //问答节点
        if (ignore || abort) {
          nodeChat = true;
          const workflowOperation: string[] = [];
          ignore && workflowOperation.push('ignore');
          abort && workflowOperation.push('abort');
          setWorkflowOperation(workflowOperation);
        }
        nodeChatContent += content || '';
        //判断是否是选项
        if (nodeChat && option) {
          setIsWorkflowOption(true);
          setWorkflowOption({
            option: (option as (Option & { content_type?: string })[]).map(
              item => ({
                ...item,
                contentType: item.contentType ?? item.content_type,
              })
            ),
            content: nodeChatContent,
          });
        }
        if (!error && !ERROR_CODE.includes(code || 0)) {
          if (end) {
            ended = true;
            completeConversationForm(form, deCodedData.paused === true);
            // 完成流式消息，添加sid和id
            finishStreamingMessage(sidRef.current, reqIdRef.current);
            controller.abort('结束');
            return;
          }
          // 更新流式消息内容
          ans = `${ans}${choices?.[0]?.delta?.content || ''}`;
          updateStreamingMessage(ans);
        } else {
          ended = true;
          if (runState === 'FAILED' || runState === 'CANCELLED')
            completeConversationForm(form);
          //统一的报错处理
          updateStreamingMessage(
            runState === 'EFFECT_UNKNOWN'
              ? '执行结果待核对，请先核对原运行，不要重复派发。'
              : ERROR_TEXT
          );
          finishStreamingMessage(sidRef.current, reqIdRef.current);
          controller.abort('错误结束');
          return;
        }
      },
      onerror(err: Error): void {
        if (ownsConnection()) {
          clearStreamingMessage();
          setIsLoading(false);
          if (!controller.signal.aborted)
            message.error(err.message || '消息连接中断，可重读同一次运行。');
        }
        controller.abort('连接错误');
        console.warn('esError', err);
      },
      onclose(): void {
        if (!ended && !controller.signal.aborted)
          throw new Error('消息连接中断，可重读同一次运行。');
      },
    }).catch((err: Error) => {
      if (ownsConnection()) {
        clearStreamingMessage();
        setIsLoading(false);
      }
      controller.abort('请求失败');
      console.error('fetchError', err);
    });
  };

  //发送消息
  const onSendMsg = async (params: {
    msg: string;
    workflowOperation?: string;
    version?: string;
    fileUrl?: string;
    onSendCallback?: () => void;
  }) => {
    setIsWorkflowOption(false);
    setWorkflowOption({ option: [], content: '' });
    const { msg, workflowOperation, version, fileUrl, onSendCallback } = params;
    let esURL = `${baseURL}/chat-message/chat`;
    const form = new FormData();
    form.append('text', msg || '');
    form.append('chatId', `${currentChatId}`);
    form.append('workflowVersion', version || '');
    workflowOperation && form.append('workflowOperation', workflowOperation);
    try {
      if (fileUrl) {
        const owned = normalizeOwnedFileRequest({ fileUrl }).fileUrl;
        if (!/^paiflow-file:[0-9a-f-]{36}$/.test(owned))
          throw new Error('附件必须是当前会话已上传的中心对象');
        form.append('fileUrl', owned);
      }
      const route = prepareConversationForm(currentChatId, form, 'chat');
      if (route === 'resume') esURL = `${baseURL}/chat-message/resume`;
    } catch (error) {
      setIsLoading(false);
      message.error((error as Error).message);
      return;
    }
    // 执行回调函数
    onSendCallback && onSendCallback();
    fetchSSE(esURL, form);
  };

  //重新回答
  const handleReAnswer = async (params: { requestId: number }) => {
    const { requestId } = params;
    const esURL = `${baseURL}/chat-message/re-answer`;
    const form = new FormData();
    form.append('requestId', requestId.toString());
    form.append('chatId', `${currentChatId}`);
    try {
      prepareConversationForm(currentChatId, form, 're-answer');
    } catch (error) {
      setIsLoading(false);
      message.error((error as Error).message);
      return;
    }
    fetchSSE(esURL, form, false);
  };

  //去对话页面
  const handleToChat = (botId: number) => {
    navigate(`/chat/${botId}`);
  };

  const handleFlowToChat = (item: any) => {
    let url = `${location.origin}/chat/${item?.botId}`;
    if (item?.version) {
      url += `?version=${item?.version}`;
    }
    window.open(url, '_blank');
  };

  return {
    onSendMsg,
    handleToChat,
    handleFlowToChat,
    fetchSSE,
    handleReAnswer,
  };
};

export default useChat;
