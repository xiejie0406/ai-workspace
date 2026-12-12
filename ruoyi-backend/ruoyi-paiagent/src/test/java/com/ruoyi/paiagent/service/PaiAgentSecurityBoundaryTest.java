package com.ruoyi.paiagent.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import com.ruoyi.paiagent.entity.Workflow;
import com.ruoyi.paiagent.mapper.WorkflowMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 独立边界检查：仅内存身份和Mapper替身，不访问业务库、凭据库或供应商。 */
class PaiAgentSecurityBoundaryTest {
    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void workflowReadAllowsOwnerAndAdminButRejectsAnotherUser() {
        WorkflowMapper mapper = mock(WorkflowMapper.class);
        Workflow workflow = new Workflow();
        workflow.setId(42L);
        workflow.setOwnerId(10L);
        when(mapper.selectById(42L)).thenReturn(workflow);
        WorkflowService service = new WorkflowService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);

        authenticate(10L);
        assertSame(workflow, service.getById(42L));
        authenticate(11L);
        assertNull(service.getById(42L));
        authenticate(1L);
        assertSame(workflow, service.getById(42L));
    }

    @Test
    void deletingAnotherUsersWorkflowDoesNotReachDeleteMapper() {
        WorkflowMapper mapper = mock(WorkflowMapper.class);
        Workflow workflow = new Workflow();
        workflow.setId(42L);
        workflow.setOwnerId(10L);
        when(mapper.selectById(42L)).thenReturn(workflow);
        WorkflowService service = new WorkflowService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        authenticate(11L);

        assertThrows(IllegalArgumentException.class, () -> service.deleteWorkflow(42L));
        verify(mapper).selectById(42L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void modelRuntimeSecretIsAbsentFromBothJsonSerializers() throws Exception {
        LLMGlobalConfig config = new LLMGlobalConfig();
        config.setSecretRef("ai.paiagent.test");
        config.setApiKey("offline-sensitive-fixture");
        String fastJson = JSON.toJSONString(config);
        String platformJson = new tools.jackson.databind.ObjectMapper().writeValueAsString(config);
        for (String serialized : new String[] { fastJson, platformJson }) {
            assertFalse(serialized.contains("offline-sensitive-fixture"));
            assertFalse(serialized.contains("apiKey"));
            assertTrue(serialized.contains("ai.paiagent.test"));
        }
    }

    @Test
    void anotherProjectAliasIsRejectedBeforeResolvingAnySecret() {
        ManagedSecretService secrets = mock(ManagedSecretService.class);
        LLMGlobalConfigService service = new LLMGlobalConfigService();
        ReflectionTestUtils.setField(service, "secretResolver", new PaiAgentSecretResolver(secrets));

        assertThrows(IllegalArgumentException.class,
                () -> service.resolveSecret("ai.paiflow.test"));
        verifyNoInteractions(secrets);
    }

    @Test
    void aliasPrefixDoesNotOverrideSecretProjectOwnership() {
        ManagedSecretService secrets = mock(ManagedSecretService.class);
        var metadata = new ManagedSecretService.Metadata("ai.paiagent.test", "AI", "paiflow",
                "openai", "chat", "api-key", "离线测试", "ACTIVE", 1, 1L, LocalDateTime.now());
        when(secrets.resolve("AI", "ai.paiagent.test"))
                .thenReturn(new ManagedSecretService.Resolved(metadata, "offline-sensitive-fixture"));
        LLMGlobalConfigService service = new LLMGlobalConfigService();
        ReflectionTestUtils.setField(service, "secretResolver", new PaiAgentSecretResolver(secrets));

        assertThrows(IllegalArgumentException.class,
                () -> service.resolveSecret("ai.paiagent.test"));
    }

    private void authenticate(Long userId) {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName("offline-" + userId);
        LoginUser principal = new LoginUser(userId, 1L, user, Set.of("paiagent:workflow:query"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
