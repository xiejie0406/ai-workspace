package com.ruoyi.fashion.controller.rest.agent;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.fashion.application.agent.run.FashionDialoguePreviewService;
import com.ruoyi.fashion.configuration.FashionModuleEnabled;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@FashionModuleEnabled
@Profile("local")
@ConditionalOnProperty(prefix = "fashion.ai-dialogue", name = "enabled", havingValue = "true")
@RestController
@RequestMapping("/fashion/ai-dialogue")
public class FashionDialoguePreviewController {
    private static final Set<String> CAPABILITIES = Set.of("requirement", "product", "styling");
    private final FashionDialoguePreviewService service;

    public FashionDialoguePreviewController(FashionDialoguePreviewService service) {
        this.service = service;
    }

    @PreAuthorize("@ss.hasPermi('fashion:dialogue:test')")
    @PostMapping("/test")
    public AjaxResult test(@RequestBody PreviewRequest input, HttpServletRequest request) {
        if (!isLoopback(request.getLocalAddr()) || !isLoopback(request.getRemoteAddr())) {
            return AjaxResult.error(403, "AI 对话测试仅供本机使用");
        }
        if (input == null || input.capability() == null || !CAPABILITIES.contains(input.capability())
                || !validText(input.message()) || input.context() != null
                && (input.context().size() > 6 || !input.context().stream().allMatch(FashionDialoguePreviewController::validText))) {
            return AjaxResult.error(400, "请选择测试能力，输入 1 至 1000 字，历史最多保留 6 条");
        }
        List<String> context = input.context() == null ? List.of() : input.context();
        try {
            return AjaxResult.success(service.run(Map.of("capability", input.capability(),
                    "message", input.message(), "context", context)));
        } catch (FashionDialoguePreviewService.PreviewException e) {
            return AjaxResult.error(e.getMessage(), Map.of("stage", "python"));
        }
    }

    private static boolean validText(String value) {
        return value != null && !value.isBlank() && value.length() <= 1000;
    }

    private static boolean isLoopback(String address) {
        try {
            return address != null && !address.isBlank() && InetAddress.getByName(address).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public record PreviewRequest(String capability, String message, List<String> context) { }
}
