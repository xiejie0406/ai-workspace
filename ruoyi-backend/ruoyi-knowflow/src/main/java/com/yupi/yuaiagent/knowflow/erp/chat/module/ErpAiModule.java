package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;

/**
 * ERP AI 助手模块处理器接口
 * <p>每个 ERP 模块（商品/报价/排产/仓库/财务）实现此接口，封装各自的 AI 聊天逻辑。</p>
 */
public interface ErpAiModule {

    /**
     * 模块标识，如 "item"、"quote"、"planning"、"warehouse"、"finance"
     */
    String getModuleKey();

    /**
     * 处理聊天请求
     */
    ErpChatReply chat(ErpChatRequest request);
}
