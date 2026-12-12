package com.ruoyi.paiagent.service;

import com.ruoyi.paiagent.dto.KnowledgeSearchRequest;
import com.ruoyi.paiagent.entity.KnowledgeBase;
import com.ruoyi.paiagent.entity.KnowledgeChunk;
import com.ruoyi.paiagent.mapper.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KnowledgeModelAuthorizationTest {
    @Test
    void searchDoesNotHideModelPermissionDenial() {
        Fixture fixture = new Fixture();
        when(fixture.resolver.resolveKnowledgeConfig(2L, "embedding"))
                .thenThrow(new AccessDeniedException("模型不可用"));
        KnowledgeSearchRequest request = new KnowledgeSearchRequest();
        request.setQuery("blue");

        assertThrows(AccessDeniedException.class, () -> fixture.service.search(1L, request));
        verifyNoInteractions(fixture.chunks);
    }

    @Test
    void runtimeSearchDoesNotHideMissingAuthentication() {
        Fixture fixture = new Fixture();
        when(fixture.resolver.resolveKnowledgeConfig(2L, "embedding"))
                .thenThrow(new AuthenticationCredentialsNotFoundException("未登录"));

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> fixture.service.searchRuntime("1", "blue", 5, 0.1));
        verifyNoInteractions(fixture.chunks);
    }

    @Test
    void ordinaryProviderFailureKeepsOriginalTextSearchFallback() {
        Fixture fixture = new Fixture();
        when(fixture.resolver.resolveKnowledgeConfig(2L, "embedding"))
                .thenThrow(new IllegalStateException("离线供应商错误"));
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.setId(3L);
        chunk.setContent("blue shirt");
        when(fixture.chunks.selectList(any())).thenReturn(List.of(chunk));

        var result = fixture.service.searchRuntime("1", "blue", 5, 0.1);

        assertEquals(1, ((List<?>) result.get("chunks")).size());
        assertTrue(String.valueOf(result.get("context")).contains("blue shirt"));
    }

    private static class Fixture {
        final KnowledgeBaseMapper bases = mock(KnowledgeBaseMapper.class);
        final KnowledgeChunkMapper chunks = mock(KnowledgeChunkMapper.class);
        final AgentPlanConfigResolver resolver = mock(AgentPlanConfigResolver.class);
        final KnowledgeBaseService service = new KnowledgeBaseService(bases, mock(KnowledgeDocumentMapper.class),
                chunks, mock(KnowledgeIndexTaskMapper.class), resolver, mock(VolcengineAgentPlanClient.class));

        Fixture() {
            KnowledgeBase base = new KnowledgeBase();
            base.setId(1L);
            base.setConfigId(2L);
            base.setEmbeddingModel("embedding");
            when(bases.selectById(1L)).thenReturn(base);
        }
    }
}
