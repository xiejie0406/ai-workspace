package com.ruoyi.paiagent.engine.executor.impl;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.paiagent.engine.executor.NodeExecutor;
import com.ruoyi.paiagent.engine.model.WorkflowNode;
import com.ruoyi.paiagent.mapper.*;
import com.ruoyi.paiagent.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/** 真实若依权限服务与方法安全代理，拒绝必须先于配置解析、向量调用和业务库访问。 */
class KnowledgeNodeAuthorizationTest {
    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void hiddenKnowledgeReadRejectsBothExecutorEntryPointsBeforeExternalCalls() {
        assertRejected(false);
    }

    @Test
    void hiddenKnowledgeWriteRejectsBothExecutorEntryPointsBeforeExternalCalls() {
        assertRejected(true);
    }

    private void assertRejected(boolean write) {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setUserName("offline-author");
        LoginUser login = new LoginUser(7L, 1L, user,
                Set.of("paiagent:workflow:run", "paiagent:model:query"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login, "unused", login.getAuthorities()));
        try (var context = new AnnotationConfigApplicationContext(AuthorizationFixture.class)) {
            var resolver = context.getBean(AgentPlanConfigResolver.class);
            var client = context.getBean(VolcengineAgentPlanClient.class);
            var knowledge = context.getBean(KnowledgeBaseService.class);
            NodeExecutor executor = write
                    ? new KnowledgeUpsertNodeExecutor(resolver, client, knowledge, mock(AgentMemoryService.class))
                    : new KnowledgeRetrieveNodeExecutor(resolver, client, knowledge);
            WorkflowNode node = new WorkflowNode();
            node.setId("knowledge-1");
            node.setType(write ? "knowledge_upsert" : "knowledge_retrieve");
            node.setData(Map.of("configId", 1L, "knowledgeBaseId", "17"));
            Map<String, Object> input = Map.of("input", "离线样本", "content", "离线内容");

            assertThrows(AccessDeniedException.class, () -> executor.execute(node, input));
            assertThrows(AccessDeniedException.class, () -> executor.execute(node, input, event -> {}));
            verifyNoInteractions(resolver, client,
                    context.getBean(KnowledgeBaseMapper.class), context.getBean(KnowledgeDocumentMapper.class),
                    context.getBean(KnowledgeChunkMapper.class), context.getBean(KnowledgeIndexTaskMapper.class));
        }
    }

    @EnableMethodSecurity(proxyTargetClass = true)
    static class AuthorizationFixture {
        @Bean("ss") PermissionService permissions() { return new PermissionService(); }
        @Bean KnowledgeBaseMapper bases() { return mock(KnowledgeBaseMapper.class); }
        @Bean KnowledgeDocumentMapper documents() { return mock(KnowledgeDocumentMapper.class); }
        @Bean KnowledgeChunkMapper chunks() { return mock(KnowledgeChunkMapper.class); }
        @Bean KnowledgeIndexTaskMapper tasks() { return mock(KnowledgeIndexTaskMapper.class); }
        @Bean AgentPlanConfigResolver resolver() { return mock(AgentPlanConfigResolver.class); }
        @Bean VolcengineAgentPlanClient client() { return mock(VolcengineAgentPlanClient.class); }
        @Bean KnowledgeBaseService knowledge(KnowledgeBaseMapper bases, KnowledgeDocumentMapper documents,
                KnowledgeChunkMapper chunks, KnowledgeIndexTaskMapper tasks, AgentPlanConfigResolver resolver,
                VolcengineAgentPlanClient client) {
            return new KnowledgeBaseService(bases, documents, chunks, tasks, resolver, client);
        }
    }
}
