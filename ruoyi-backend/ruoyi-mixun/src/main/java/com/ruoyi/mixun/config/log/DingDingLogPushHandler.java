package com.ruoyi.mixun.config.log;

import com.ruoyi.mixun.integration.MixunEnabled;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/** 只记录本地诊断元数据；不保留外发凭据、队列或后台发送线程。 */
@MixunEnabled
@Configuration("com.ruoyi.mixun.config.log.DingDingLogPushHandler")
@Slf4j
public class DingDingLogPushHandler {
    public void push(Exception exception, HttpServletRequest request) {
        String path = request == null ? "" : request.getRequestURI();
        String type = exception == null ? "unknown" : exception.getClass().getSimpleName();
        String position = exception == null || exception.getStackTrace().length == 0 ? "" : exception.getStackTrace()[0].toString();
        log.error("密询请求失败：path={}, type={}, position={}", path, type, position);
    }
    public void pushMessage(String message) {
        // 旧调用方可能将认证code拼进消息，故不记录原消息正文。
        log.warn("密询本地诊断事件，消息长度={}", message == null ? 0 : message.length());
    }
}
