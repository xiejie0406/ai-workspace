package com.ruoyi.paiagent.service;

import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import com.ruoyi.paiagent.mapper.LLMGlobalConfigMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LLMGlobalConfigMetadataTest {
    @Test
    void metadataAndDeletionDoNotResolveInactiveCredentials() {
        LLMGlobalConfigMapper mapper = mock(LLMGlobalConfigMapper.class);
        ManagedSecretService secrets = mock(ManagedSecretService.class);
        LLMGlobalConfig config = config();
        when(mapper.selectById(17L)).thenReturn(config);
        LLMGlobalConfigService service = service(mapper, secrets);

        assertSame(config, service.getMetadataById(17L));
        service.deleteConfig(17L);

        verify(mapper).hardDeleteById(17L);
        verifyNoInteractions(secrets);
        assertNull(config.getApiKey());
    }

    @Test
    void executionLookupStillRejectsInactiveCredentials() {
        LLMGlobalConfigMapper mapper = mock(LLMGlobalConfigMapper.class);
        ManagedSecretService secrets = mock(ManagedSecretService.class);
        when(mapper.selectById(17L)).thenReturn(config());
        when(secrets.resolve("AI", "ai.paiagent.offline"))
                .thenThrow(new IllegalStateException("离线凭据未启用"));
        LLMGlobalConfigService service = service(mapper, secrets);

        assertThrows(IllegalStateException.class, () -> service.getById(17L));
        verify(secrets).resolve("AI", "ai.paiagent.offline");
    }

    private LLMGlobalConfig config() {
        LLMGlobalConfig config = new LLMGlobalConfig();
        config.setId(17L);
        config.setSecretRef("ai.paiagent.offline");
        config.setProvider("openai");
        config.setIsDefault(0);
        return config;
    }

    private LLMGlobalConfigService service(LLMGlobalConfigMapper mapper, ManagedSecretService secrets) {
        LLMGlobalConfigService service = new LLMGlobalConfigService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "secretResolver", new PaiAgentSecretResolver(secrets));
        return service;
    }
}
