package com.ruoyi.paiagent.service;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.paiagent.config.PaiAgentTaskRequestAttributes;
import com.ruoyi.paiagent.controller.ExecutionController;
import com.ruoyi.paiagent.dto.ExecutionRequest;
import com.ruoyi.paiagent.dto.ExecutionResponse;
import com.ruoyi.paiagent.engine.EngineSelector;
import com.ruoyi.paiagent.engine.WorkflowExecutor;
import com.ruoyi.paiagent.engine.llm.ChatClientFactory;
import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import com.ruoyi.paiagent.entity.Workflow;
import com.ruoyi.paiagent.mapper.LLMGlobalConfigMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 先结束原 Servlet wrapper，再运行真实异步线程及若依方法鉴权；没有真实模型调用。 */
class ExecutionRequestContextTest {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void completedHttpRequestDoesNotBreakAuthorizedBackgroundNodesOrLeakContext() throws Exception {
        runAsyncCase(true);
    }

    @Test
    void unauthorizedBackgroundNodeStillCannotReachModelClient() throws Exception {
        runAsyncCase(false);
    }

    @Test
    void rejectedExecutionDoesNotRetainAnUnusedEmitter() {
        var selector = mock(EngineSelector.class);
        var controller = controller(command -> { throw new RejectedExecutionException("offline-full"); }, selector);
        assertThrows(IllegalStateException.class, () -> controller.executeWorkflowStream(1L, request()));
        assertTrue(((Map<?, ?>) ReflectionTestUtils.getField(controller, "emitters")).isEmpty());
        verifyNoInteractions(selector);
    }

    private void runAsyncCase(boolean modelAllowed) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(ModelFixture.class)) {
            var provider = mock(ChatClientFactory.class);
            var selector = mock(EngineSelector.class);
            var engine = mock(WorkflowExecutor.class);
            AtomicReference<RequestAttributes> seenAttributes = new AtomicReference<>();
            AtomicReference<Throwable> rejected = new AtomicReference<>();
            when(selector.selectEngine(any())).thenReturn(engine);
            when(engine.executeWithCallback(any(), anyString(), any())).thenAnswer(invocation -> {
                RequestAttributes attributes = RequestContextHolder.currentRequestAttributes();
                seenAttributes.set(attributes);
                assertInstanceOf(PaiAgentTaskRequestAttributes.class, attributes);
                assertNull(attributes.getAttribute("caller-only", RequestAttributes.SCOPE_REQUEST));
                assertThrows(UnsupportedOperationException.class, attributes::getSessionId);
                assertThrows(UnsupportedOperationException.class, () -> attributes.resolveReference(RequestAttributes.REFERENCE_REQUEST));
                try {
                    LLMGlobalConfig model = context.getBean(LLMGlobalConfigService.class).getById(17L);
                    provider.createClient("openai", "https://offline.example", model.getApiKey(), "offline-model", 0.7);
                    return new ExecutionResponse();
                } catch (RuntimeException denied) {
                    rejected.set(denied);
                    throw denied;
                }
            });

            QueuedExecutor queue = new QueuedExecutor();
            var controller = controller(queue, selector);
            SysUser user = new SysUser();
            user.setUserId(10L);
            var permissions = modelAllowed ? Set.of("paiagent:workflow:run", "paiagent:model:query") : Set.of("paiagent:workflow:run");
            var login = new LoginUser(10L, 1L, user, permissions);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(login, null, login.getAuthorities()));
            var original = new ServletRequestAttributes(new MockHttpServletRequest());
            original.setAttribute("caller-only", "not-copied", RequestAttributes.SCOPE_REQUEST);
            RequestContextHolder.setRequestAttributes(original);
            controller.executeWorkflowStream(1L, request());
            original.requestCompleted();
            RequestContextHolder.resetRequestAttributes();
            SecurityContextHolder.clearContext();

            var worker = Executors.newSingleThreadExecutor();
            try {
                worker.submit(queue.task).get(60, TimeUnit.SECONDS);
                worker.submit(() -> {
                    assertNull(RequestContextHolder.getRequestAttributes());
                    assertNull(SecurityContextHolder.getContext().getAuthentication());
                }).get(60, TimeUnit.SECONDS);
            } finally {
                worker.shutdownNow();
            }
            assertNotNull(seenAttributes.get());
            assertThrows(IllegalStateException.class,
                    () -> seenAttributes.get().getAttribute("PERMISSION_CONTEXT", RequestAttributes.SCOPE_REQUEST));
            if (modelAllowed) {
                assertNull(rejected.get());
                verify(provider).createClient(eq("openai"), anyString(), eq("offline-model-key"), anyString(), eq(0.7));
            } else {
                assertInstanceOf(AccessDeniedException.class, rejected.get());
                verifyNoInteractions(provider);
                verifyNoInteractions(context.getBean(LLMGlobalConfigMapper.class));
            }
        }
    }

    private ExecutionController controller(Executor executor, EngineSelector selector) {
        WorkflowService workflows = mock(WorkflowService.class);
        Workflow flow = new Workflow();
        flow.setId(1L);
        when(workflows.getById(1L)).thenReturn(flow);
        var controller = new ExecutionController();
        ReflectionTestUtils.setField(controller, "workflowService", workflows);
        ReflectionTestUtils.setField(controller, "engineSelector", selector);
        ReflectionTestUtils.setField(controller, "executionPool", executor);
        return controller;
    }

    private ExecutionRequest request() {
        var request = new ExecutionRequest();
        request.setInputData("offline");
        return request;
    }

    private static class QueuedExecutor implements Executor {
        Runnable task;
        public void execute(Runnable command) { task = command; }
    }

    @EnableMethodSecurity(proxyTargetClass = true)
    static class ModelFixture {
        @Bean("ss")
        PermissionService permissions() { return new PermissionService(); }

        @Bean
        ManagedSecretService secrets() {
            var secrets = mock(ManagedSecretService.class);
            var metadata = new ManagedSecretService.Metadata("ai.paiagent.offline", "AI", "paiagent",
                    "openai", "chat", "api-key", "离线用途", "ACTIVE", 1, 1L, LocalDateTime.now());
            when(secrets.resolve("AI", "ai.paiagent.offline"))
                    .thenReturn(new ManagedSecretService.Resolved(metadata, "offline-model-key"));
            return secrets;
        }

        @Bean
        PaiAgentSecretResolver resolver(ManagedSecretService secrets) { return new PaiAgentSecretResolver(secrets); }

        @Bean
        LLMGlobalConfigMapper mapper() {
            var mapper = mock(LLMGlobalConfigMapper.class);
            var model = new LLMGlobalConfig();
            model.setId(17L);
            model.setSecretRef("ai.paiagent.offline");
            when(mapper.selectById(17L)).thenReturn(model);
            return mapper;
        }

        @Bean
        LLMGlobalConfigService models() { return new LLMGlobalConfigService(); }
    }
}
