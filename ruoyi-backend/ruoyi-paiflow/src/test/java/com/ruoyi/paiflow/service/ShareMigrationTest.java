package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.AgentRecord;
import com.ruoyi.paiflow.mapper.AgentMapper;
import com.ruoyi.paiflow.mapper.ShareMapper;
import com.ruoyi.system.secret.ManagedSecretCrypto;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShareMigrationTest {
    final ShareMapper mapper=mock(ShareMapper.class);
    final AgentMapper agents=mock(AgentMapper.class);
    final DefaultPersonalSpaceService defaults=mock(DefaultPersonalSpaceService.class);
    final ResourceAccessService access=mock(ResourceAccessService.class);
    final ManagedSecretCrypto crypto=mock(ManagedSecretCrypto.class);
    final ConversationService conversations=mock(ConversationService.class);
    final ShareService service=new ShareService(mapper,agents,defaults,access,crypto,conversations);
    ShareMigrationTest(){
        var selection=new DefaultPersonalSpaceService.Selection(1,8L,false);
        when(access.requirePermission(anyString())).thenReturn(1L);
        when(defaults.select("8",null,"paiflow:agent:query")).thenReturn(selection);
        when(defaults.existing(selection,"paiflow:agent:query")).thenReturn(8L);
        when(agents.find(9)).thenReturn(agent());when(agents.lock(9)).thenReturn(agent());
    }
    @Test void validShareReusesEncryptedOriginalIdentifierWithoutCreatingAnotherConversation(){
        String token=ShareService.token();var row=row();row.put("tokenHash",ApiKeyService.hash(token));
        when(mapper.active(8,1,9,2)).thenReturn(List.of(row));
        when(crypto.decrypt(eq("PLATFORM"),eq("paiflow-share:share-1"),eq(1),any())).thenReturn(token);
        assertEquals(token,service.create("8",JSONObject.of("relateType",0,"relateId",9)).getString("shareAgentKey"));
        verify(mapper,never()).insert(any());verifyNoInteractions(conversations);
    }
    @Test void newIdentifierIsEncryptedAndLookupUsesOnlyItsDigest(){
        when(mapper.active(8,1,9,2)).thenReturn(List.of());when(mapper.insert(any())).thenReturn(1);
        when(crypto.encrypt(eq("PLATFORM"),anyString(),eq(1),anyString())).thenReturn(new ManagedSecretCrypto.Envelope("master-1",new byte[12],new byte[64]));
        var output=service.create("8",JSONObject.of("relateType",0,"relateId",9));String token=output.getString("shareAgentKey");
        assertTrue(token.matches("pfs_[A-Za-z0-9_-]{43}"));
        @SuppressWarnings("unchecked") ArgumentCaptor<Map<String,Object>> capture=ArgumentCaptor.forClass(Map.class);
        verify(mapper).insert(capture.capture());var saved=capture.getValue();
        assertEquals(ApiKeyService.hash(token),saved.get("tokenHash"));assertFalse(saved.values().contains(token));
        assertTrue(saved.get("tokenCiphertext") instanceof byte[]);
    }
    @Test void revokedLinkCannotCreateChatEvenWhenCallerCanReadAgent(){
        String token=ShareService.token();var row=row();row.put("state","REVOKED");
        when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);when(mapper.lock("share-1")).thenReturn(row);
        assertThrows(ServiceException.class,()->service.accept("8",token));verifyNoInteractions(conversations);
    }
    @Test void linkDoesNotBecomeCrossSpaceAuthorization(){
        String token=ShareService.token();var row=row();when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);
        var selection=new DefaultPersonalSpaceService.Selection(1,10L,false);
        when(defaults.select("10",null,"paiflow:agent:query")).thenReturn(selection);when(defaults.existing(selection,"paiflow:agent:query")).thenReturn(10L);
        assertThrows(ServiceException.class,()->service.accept("10",token));verifyNoInteractions(conversations);
    }
    @Test void activeSameSpaceLinkUsesExistingConversationService(){
        String token=ShareService.token();var row=row();when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);
        when(mapper.lock("share-1")).thenReturn(row);when(mapper.find("share-1")).thenReturn(row);
        when(conversations.create(eq("8"),any())).thenReturn(JSONObject.of("id",44L));
        assertEquals(44L,service.accept("8",token).getLongValue("id"));
        verify(conversations).create("8",JSONObject.of("botId",9L));
    }
    @Test void expiryOrSourceVersionChangeInvalidatesLink(){
        var row=row();assertTrue(ShareService.valid(row,agent()));row.put("agentRevision",3L);assertFalse(ShareService.valid(row,agent()));
        row.put("agentRevision",2L);row.put("expiresAt",LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));assertFalse(ShareService.valid(row,agent()));
    }
    @Test void staleRevokeDoesNotChangeState(){
        var row=row();when(mapper.find("share-1")).thenReturn(row);when(mapper.lock("share-1")).thenReturn(row);
        assertThrows(ServiceException.class,()->service.revoke("share-1",2));verify(mapper,never()).revoke(anyString(),anyLong());
    }
    @Test void recipientPolicyIsCanonicalAndCanOnlyNarrowPlatformAccess(){
        assertEquals("[1,2]",ShareService.recipients(List.of(2L,1L)));
        assertThrows(ServiceException.class,()->ShareService.recipients(List.of(1L,1L)));
        String token=ShareService.token();var row=row();row.put("allowedUserIdsJson","[2]");
        when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);when(mapper.lock("share-1")).thenReturn(row);
        assertThrows(ServiceException.class,()->service.accept("8",token));verifyNoInteractions(conversations);
    }
    @Test void revokedCreatePermissionAfterResourceLockDoesNotDiscloseOrPersist(){
        when(access.requirePermission("paiflow:share:create")).thenReturn(1L).thenThrow(new ServiceException("permission revoked",403));
        assertThrows(ServiceException.class,()->service.create("8",JSONObject.of("relateType",0,"relateId",9)));
        verify(mapper,never()).insert(any());verifyNoInteractions(crypto);
    }
    static AgentRecord agent(){var a=new AgentRecord();a.setId(9L);a.setSpaceId(8L);a.setOwnerUserId(1L);a.setRevision(2L);a.setDeleted(0);return a;}
    static Map<String,Object> row(){var row=new LinkedHashMap<String,Object>();row.put("id","share-1");row.put("agentId",9L);row.put("spaceId",8L);row.put("ownerUserId",1L);row.put("agentRevision",2L);row.put("allowedUserIdsJson","[]");row.put("state","ACTIVE");row.put("revision",0L);row.put("expiresAt",LocalDateTime.now(ZoneOffset.UTC).plusDays(1));row.put("encryptionKeyId","master-1");row.put("tokenNonce",new byte[12]);row.put("tokenCiphertext",new byte[64]);return row;}
}
