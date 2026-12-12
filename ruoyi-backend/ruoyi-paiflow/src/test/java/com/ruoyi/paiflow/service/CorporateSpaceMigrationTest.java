package com.ruoyi.paiflow.service;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.SpaceMapper;
import com.ruoyi.system.service.ISysUserService;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class CorporateSpaceMigrationTest {
    SpaceMapper mapper;ResourceAccessService access;IdentityMappingService identities;SpaceService service;TeamRecord team;TeamMember member;
    @BeforeEach void setup() {
        mapper=mock(SpaceMapper.class);access=mock(ResourceAccessService.class);identities=mock(IdentityMappingService.class);
        var user=new SysUser();user.setUserId(42L);user.setUserName("fixture");when(identities.current()).thenReturn(new LoginUser(42L,8L,user,Set.of()));when(access.requirePermission(anyString())).thenReturn(42L);
        service=new SpaceService(mapper,access,identities,mock(ISysUserService.class));team=new TeamRecord();team.setId(3L);team.setServiceType(2);team.setExpireTime(java.time.LocalDateTime.now(java.time.Clock.systemUTC()).plusDays(1));
        member=new TeamMember();member.setUserId(42L);member.setRole(2);member.setStatus("active");when(mapper.team(3)).thenReturn(team);when(mapper.lockTeam(3)).thenReturn(team);when(mapper.teamMember(3,42)).thenReturn(member);
    }
    @Test void discoveryIncludesPendingWithoutGrantingSpaceResourceAccess() {
        var space=new SpaceRecord();space.setId(9L);space.setName("Discoverable");space.setOwnerUserId(50L);space.setTeamId(3L);space.setDeleted(0);space.setRevision(0L);
        when(mapper.teamSpaces(3)).thenReturn(List.of(space));when(mapper.pendingApplication(9,42)).thenReturn(1L);
        var found=service.listCorporate(3,null,false);assertEquals(3,found.get(0).applyStatus());assertEquals(0,found.get(0).userRole());assertTrue(service.listCorporate(3,null,true).isEmpty());
        verify(access,never()).requireSpace(anyLong(),anyString(),anyInt(),anyBoolean());
        member.setStatus("removed");assertEquals(404,assertThrows(ServiceException.class,()->service.listCorporate(3,null,false)).getCode());
    }
    @Test void expiredEntitlementAndOrdinaryTeamMemberCannotCreateSpace() {
        team.setExpireTime(java.time.LocalDateTime.now(java.time.Clock.systemUTC()).minusSeconds(1));assertEquals(403,assertThrows(ServiceException.class,()->service.createCorporate(3,"Test",null,null)).getCode());
        team.setExpireTime(java.time.LocalDateTime.now(java.time.Clock.systemUTC()).plusDays(1));member.setRole(3);assertEquals(403,assertThrows(ServiceException.class,()->service.createCorporate(3,"Test",null,null)).getCode());verify(mapper,never()).insert(any());
    }
    @Test void corporateUpdateRejectsCrossTeamAndStaleRevision() {
        var space=new SpaceRecord();space.setId(9L);space.setTeamId(4L);space.setKind("team");space.setRevision(2L);when(access.requireSpace(9,"paiflow:space:edit",2,true)).thenReturn(space);
        assertEquals(404,assertThrows(ServiceException.class,()->service.updateCorporate(3,9,"Test",null,null,2L)).getCode());space.setTeamId(3L);
        assertEquals(409,assertThrows(ServiceException.class,()->service.updateCorporate(3,9,"Test",null,null,1L)).getCode());verify(mapper,never()).update(any());
    }
}
