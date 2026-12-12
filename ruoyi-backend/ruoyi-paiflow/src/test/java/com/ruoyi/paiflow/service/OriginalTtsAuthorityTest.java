package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.secret.ManagedSecretService;
import com.ruoyi.common.exception.ServiceException;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class OriginalTtsAuthorityTest {
 @Test void ordinaryToolProfileOrBrowserSigningApprovalNeverApprovesTtsExecution(){var f=new Fixture();f.settings.setProfiles(List.of());assertThrows(ServiceException.class,()->f.authority.grant(f.fixed,7));verifyNoInteractions(f.secrets);}
 @Test void exactToolVersionActorAndPurposeAreRequired(){var f=new Fixture();assertEquals("spark",f.authority.grant(f.fixed,7).source());assertThrows(ServiceException.class,()->f.authority.grant(f.fixed,8));f.profile.setVersionId(3);assertThrows(ServiceException.class,()->f.authority.grant(f.fixed,7));verifyNoInteractions(f.secrets);}
 @Test void keyRotationOrProfileChangeInvalidatesCurrentPrivateCall(){var f=new Fixture();var grant=f.authority.grant(f.fixed,7);var material=f.authority.material(grant);f.authority.current(f.fixed,7,grant,material);f.profile.setMaximumTextBytes(9000);assertThrows(ServiceException.class,()->f.authority.current(f.fixed,7,grant,material));f.profile.setMaximumTextBytes(8000);when(f.secrets.metadata("AI","key")).thenReturn(f.metadata("key","api-key",2));assertThrows(ServiceException.class,()->f.authority.current(f.fixed,7,grant,material));assertFalse(material.toString().contains("unit-private"));}
 @Test void wrongSecretCapabilityCannotBeUsed(){var f=new Fixture();var grant=f.authority.grant(f.fixed,7);when(f.secrets.resolve("AI","secret")).thenReturn(new ManagedSecretService.Resolved(f.metadata("secret","api-key",1),"unit-private-secret"));assertThrows(ServiceException.class,()->f.authority.material(grant));}
 static class Fixture {
  final OriginalTtsProperties settings=new OriginalTtsProperties();final OriginalTtsProperties.Profile profile=new OriginalTtsProperties.Profile();final ManagedSecretService secrets=mock(ManagedSecretService.class);final ToolRuntimeCatalog tools=mock(ToolRuntimeCatalog.class);final OriginalTtsAuthority authority=new OriginalTtsAuthority(settings,tools,secrets);
  final ToolRuntimeCatalog.Fixed fixed=new ToolRuntimeCatalog.Fixed("tool:1:version:2:operation:eA",JSONObject.of("pluginId",ManagedOriginalTtsProducer.TTS_PLUGIN,"operationId","x"),new JSONObject(),1,2,42,7,"hash");
  Fixture(){profile.setEnabled(true);profile.setToolId(1);profile.setVersionId(2);profile.setConfigurationHash("hash");profile.setOperationId("x");profile.setSource("spark");profile.setAppId("managed-app");profile.setApiKeyAlias("key");profile.setApiSecretAlias("secret");profile.setVoices(List.of("xiaoyan"));profile.setAllowedUserIds(List.of(7L));profile.setAllowedSpaceIds(List.of(42L));settings.setProfiles(List.of(profile));when(secrets.resolve("AI","key")).thenReturn(new ManagedSecretService.Resolved(metadata("key","api-key",1),"unit-private-key"));when(secrets.resolve("AI","secret")).thenReturn(new ManagedSecretService.Resolved(metadata("secret","api-secret",1),"unit-private-secret"));when(secrets.metadata("AI","key")).thenReturn(metadata("key","api-key",1));when(secrets.metadata("AI","secret")).thenReturn(metadata("secret","api-secret",1));}
  ManagedSecretService.Metadata metadata(String alias,String mode,int version){return new ManagedSecretService.Metadata(alias,"AI","paiflow","xfyun","tts-hmac",mode,"unit","ACTIVE",version,1L,null);}
 }
}
