package com.yupi.yuaiagent.knowflow.erp.chat;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.chat.module.ErpAiModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * ERP AI 助手聊天调度器
 * <p>根据请求中的 module 字段路由到对应的 Module 处理器。</p>
 */
@Slf4j
@Service
public class ErpAiChatService {

    private final Map<String, ErpAiModule> moduleMap;

    public ErpAiChatService(List<ErpAiModule> modules) {
        this.moduleMap = modules.stream()
                .collect(Collectors.toMap(ErpAiModule::getModuleKey, Function.identity()));
        log.info("已注册 ERP AI 聊天模块: {}", moduleMap.keySet());
    }

    public ErpChatReply chat(ErpChatRequest request) {
        String module = request.module();
        if (module == null || module.isBlank()) {
            throw new IllegalArgumentException("module 参数不能为空");
        }

        ErpAiModule handler = moduleMap.get(module);
        if (handler == null) {
            throw new IllegalArgumentException("未知的 AI 助手模块: " + module + "，支持的模块: " + moduleMap.keySet());
        }

        log.debug("路由 AI 聊天请求到模块: {}", module);
        return handler.chat(request);
    }
}
