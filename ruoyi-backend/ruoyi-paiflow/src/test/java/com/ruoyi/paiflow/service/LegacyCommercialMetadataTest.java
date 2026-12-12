package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.domain.SpaceRecord;
import com.ruoyi.paiflow.mapper.SpaceMapper;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class LegacyCommercialMetadataTest {
 @Test void defaultCommercialPortDoesNotPretendFreeOrEnterprise(){var policy=new SpaceService.CapacityPolicy(){public SpaceService.TeamEntitlement teamCreation(long actor){return null;}public int maximumMembers(long actor,Long team){return 0;}};assertThrows(RuntimeException.class,()->policy.commercial(7,42,null));var f=new Fixture();assertThrows(RuntimeException.class,()->f.spaces.commercial("42",false));}
 @Test void responseScopeExpiryAndTeamAreAuthoritative(){var f=new Fixture();var policy=mock(SpaceService.CapacityPolicy.class);f.spaces.useCapacityPolicy(policy);when(policy.commercial(7,42,null)).thenReturn(snapshot(8,42,null));assertThrows(RuntimeException.class,()->f.spaces.commercial("42",false));when(policy.commercial(7,42,null)).thenReturn(snapshot(7,42,null));assertEquals("verified-fixture",f.spaces.commercial("42",false).source());assertThrows(RuntimeException.class,()->f.spaces.commercial("42",true));when(policy.commercial(7,42,null)).thenReturn(new SpaceService.CommercialSnapshot(7,42,null,"source",Instant.now().minusSeconds(60),Instant.now().minusSeconds(1),List.of(),List.of(),false));assertThrows(RuntimeException.class,()->f.spaces.commercial("42",false));}
 @Test void projectsOnlyVerifiedOriginalFieldsWithoutCreatingEntitlement(){var spaces=mock(SpaceService.class);when(spaces.commercial("42",false)).thenReturn(snapshot(7,42,null));when(spaces.commercial("42",null)).thenReturn(snapshot(7,42,null));var service=new LegacyCommercialMetadataService(spaces);assertEquals("FREE_EDITION",service.metadata("42",false).getFirst().get("menu"));assertFalse(service.special("42"));assertEquals(List.of(),service.orders("42",1,50));verify(spaces,times(3)).commercial(eq("42"),nullable(Boolean.class));}
 static SpaceService.CommercialSnapshot snapshot(long actor,long space,Long team){return new SpaceService.CommercialSnapshot(actor,space,team,"verified-fixture",Instant.now().minusSeconds(1),Instant.now().plusSeconds(60),List.of(),List.of(JSONObject.of("menu","FREE_EDITION","startTime","2026-01-01","endTime","2026-12-31","isExpired",false)),false);}
 static class Fixture{final ResourceAccessService access=mock(ResourceAccessService.class);final SpaceService spaces=new SpaceService(mock(SpaceMapper.class),access,mock(IdentityMappingService.class),mock(com.ruoyi.system.service.ISysUserService.class));Fixture(){var defaults=mock(DefaultPersonalSpaceService.class);when(defaults.select(eq("42"),isNull(),anyString())).thenReturn(new DefaultPersonalSpaceService.Selection(7,42L,false));when(defaults.existing(any(),anyString())).thenReturn(42L);spaces.useDefaultSpaces(defaults);when(access.requireSpace(42,"paiflow:space:query",3,false)).thenReturn(new SpaceRecord());}}
}
