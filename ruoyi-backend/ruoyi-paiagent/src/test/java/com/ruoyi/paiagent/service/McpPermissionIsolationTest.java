package com.ruoyi.paiagent.service;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.paiagent.controller.McpToolConfigController;
import com.ruoyi.paiagent.dto.AgentPlanWebSearchMcpRequest;
import com.ruoyi.paiagent.entity.McpToolConfig;
import com.ruoyi.paiagent.mapper.McpToolConfigMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 运行真实若依权限表达式；MCP 凭据管理不能暗中依赖模型查询权限。 */
class McpPermissionIsolationTest {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)
            attributes.requestCompleted();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void mcpOnlyEditorCanCreateCredentialReferenceWithoutModelPermission() {
        authenticate(Set.of("paiagent:mcp:edit"));
        try (var context = new AnnotationConfigApplicationContext(PermissionFixture.class)) {
            var controller = context.getBean(McpToolConfigController.class);
            var result = controller.createAgentPlanWebSearch(request());
            assertEquals(200, result.getCode());
            assertEquals("${secret:ai.paiagent.mcp-offline}",
                    ((Map<?, ?>) result.getData().get("env")).get(McpToolConfigService.SEARCH_API_KEY_ENV));
            verify(context.getBean(ManagedSecretService.class)).resolve("AI", "ai.paiagent.mcp-offline");
            assertTrue(context.getBeansOfType(LLMGlobalConfigService.class).isEmpty());
        }
    }

    @Test
    void modelPermissionDoesNotGrantMcpManagement() {
        authenticate(Set.of("paiagent:model:query"));
        try (var context = new AnnotationConfigApplicationContext(PermissionFixture.class)) {
            assertThrows(AccessDeniedException.class,
                    () -> context.getBean(McpToolConfigController.class).createAgentPlanWebSearch(request()));
            verifyNoInteractions(context.getBean(ManagedSecretService.class));
        }
    }

    private AgentPlanWebSearchMcpRequest request() {
        var request = new AgentPlanWebSearchMcpRequest();
        request.setSecretRef("ai.paiagent.mcp-offline");
        return request;
    }

    private void authenticate(Set<String> permissions) {
        SysUser user = new SysUser();
        user.setUserId(10L);
        LoginUser loginUser = new LoginUser(10L, 1L, user, permissions);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @EnableMethodSecurity(proxyTargetClass = true)
    static class PermissionFixture {
        @Bean("ss")
        PermissionService permissions() { return new PermissionService(); }

        @Bean
        ManagedSecretService secrets() {
            ManagedSecretService secrets = mock(ManagedSecretService.class);
            var metadata = new ManagedSecretService.Metadata("ai.paiagent.mcp-offline", "AI", "paiagent",
                    "volcengine", "search", "api-key", "离线MCP用途", "ACTIVE", 1, 1L, LocalDateTime.now());
            when(secrets.resolve("AI", "ai.paiagent.mcp-offline"))
                    .thenReturn(new ManagedSecretService.Resolved(metadata, "offline-fixture-key"));
            return secrets;
        }

        @Bean
        PaiAgentSecretResolver resolver(ManagedSecretService secrets) { return new PaiAgentSecretResolver(secrets); }

        @Bean
        SearchInfinityMcpClient client() { return mock(SearchInfinityMcpClient.class); }

        @Bean
        McpToolConfigMapper mapper() { return mock(McpToolConfigMapper.class); }

        @Bean
        McpToolConfigService service(SearchInfinityMcpClient client) {
            McpToolConfigService service = spy(new McpToolConfigService(client));
            doAnswer(invocation -> { invocation.<McpToolConfig>getArgument(0).setId(42L); return true; })
                    .when(service).save(any(McpToolConfig.class));
            return service;
        }

        @Bean
        McpToolConfigController controller(McpToolConfigService service) { return new McpToolConfigController(service); }
    }
}
