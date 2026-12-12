package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.web.controller.business.UserInterceptController;
import com.ruoyi.mixun.admin.service.business.IUserService;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.web.utils.TokenUtil;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.redisson.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class UserInterceptBoundaryTest {
    UserInterceptController controller;IUserService users;RedissonClient redis;
    @BeforeEach void setup(){
        controller=new UserInterceptController();users=mock(IUserService.class);redis=mock(RedissonClient.class);
        ReflectionTestUtils.setField(controller,"userService",users);ReflectionTestUtils.setField(controller,"redissonClient",redis);
        var c=new User();c.setUid(4365L);when(users.selectUserByUserid(4365L)).thenReturn(c);
    }
    @Test void exactUiDurationsKeepTheirExistingSemanticsAndOnlyTheRequestedUidIsUpdated(){
        when(users.updateUserUnLockTime(eq(4365L),any())).thenReturn(1);
        for(int days:new int[]{1,3,7,30,180,365,730,999}){
            LocalDateTime before=LocalDateTime.now();assertEquals(200,controller.remove(4365L,days).get("code"));
            var until=ArgumentCaptor.forClass(LocalDateTime.class);verify(users,atLeastOnce()).updateUserUnLockTime(eq(4365L),until.capture());
            LocalDateTime actual=until.getValue();
            if(days==999)assertEquals(LocalDateTime.of(2050,1,1,0,0),actual);
            else {assertFalse(actual.isBefore(before.plusDays(days)));assertFalse(actual.isAfter(LocalDateTime.now().plusDays(days)));}
        }
        verify(users,times(8)).updateUserUnLockTime(eq(4365L),any());verifyNoInteractions(redis);
    }
    @Test void invalidDurationsAndNonPositiveIdsNeverReachStorageOrRedis(){
        for(Integer radio:new Integer[]{null,0,-1,2,366,731,Integer.MAX_VALUE})assertNotEquals(200,controller.remove(4365L,radio).get("code"));
        verifyNoInteractions(users);
        for(Long uid:new Long[]{null,0L,-1L}){
            assertNotEquals(200,controller.remove(uid,1).get("code"));
            assertNotEquals(200,controller.forbiddenLoginCancel(uid).get("code"));
            assertNotEquals(200,controller.edit(uid).get("code"));
        }
        verifyNoInteractions(users,redis);
    }
    @Test void unknownUidAndZeroAffectedRowsCannotReportSuccess(){
        assertNotEquals(200,controller.remove(999999L,1).get("code"));
        assertNotEquals(200,controller.forbiddenLoginCancel(999999L).get("code"));
        assertNotEquals(200,controller.edit(999999L).get("code"));
        verify(users,never()).updateUserUnLockTime(anyLong(),any());verify(users,never()).updateUserUnLockStatus(anyLong());verifyNoInteractions(redis);
        assertNotEquals(200,controller.remove(4365L,1).get("code"));
        assertNotEquals(200,controller.forbiddenLoginCancel(4365L).get("code"));
        when(users.updateUserUnLockStatus(4365L)).thenReturn(1);assertEquals(200,controller.forbiddenLoginCancel(4365L).get("code"));
    }
    @Test void forceOutWithoutASessionOrWithAnInconsistentTokenNeverDeletesNullOrAnotherMembersKey(){
        RBucket<String> byUid=mock(RBucket.class);RBucket<Long> byToken=mock(RBucket.class);
        when(redis.<String>getBucket(TokenUtil.getLoginUidCacheKey(4365L))).thenReturn(byUid);
        assertNotEquals(200,controller.edit(4365L).get("code"));verify(byUid,never()).delete();
        verify(redis,never()).getBucket(TokenUtil.getTokenCacheKey(null));
        when(byUid.get()).thenReturn("synthetic-session");when(redis.<Long>getBucket(TokenUtil.getTokenCacheKey("synthetic-session"))).thenReturn(byToken);
        when(byToken.get()).thenReturn(4363L);
        assertNotEquals(200,controller.edit(4365L).get("code"));verify(byUid,never()).delete();verify(byToken,never()).delete();
    }
    @Test void forceOutDeletesOnlyTheExistingMembersBidirectionalSession(){
        assertEquals(com.ruoyi.mixun.util.TokenUtil.getLoginUidCacheKey(4365L),TokenUtil.getLoginUidCacheKey(4365L));
        assertEquals(com.ruoyi.mixun.util.TokenUtil.getTokenCacheKey("synthetic-session"),TokenUtil.getTokenCacheKey("synthetic-session"));
        RBucket<String> byUid=mock(RBucket.class);RBucket<Long> byToken=mock(RBucket.class);
        when(redis.<String>getBucket(TokenUtil.getLoginUidCacheKey(4365L))).thenReturn(byUid);when(byUid.get()).thenReturn("synthetic-session");
        when(redis.<Long>getBucket(TokenUtil.getTokenCacheKey("synthetic-session"))).thenReturn(byToken);when(byToken.get()).thenReturn(4365L);
        assertNotEquals(200,controller.edit(4365L).get("code"));verify(byToken,never()).delete();
        when(byUid.compareAndSet("synthetic-session",null)).thenReturn(true);assertEquals(200,controller.edit(4365L).get("code"));verify(byToken).delete();
        verify(redis,never()).getBucket(TokenUtil.getLoginUidCacheKey(4363L));
        verify(redis,never()).getBucket(TokenUtil.getTokenCacheKey(null));
    }
    @Test void rotationBetweenReadAndRevocationLeavesTheNewSessionUntouched(){
        RBucket<String> byUid=mock(RBucket.class);RBucket<Long> oldToken=mock(RBucket.class);
        var current=new java.util.concurrent.atomic.AtomicReference<String>("old-fixture");
        when(redis.<String>getBucket(TokenUtil.getLoginUidCacheKey(4365L))).thenReturn(byUid);
        when(byUid.get()).thenAnswer(call->{String observed=current.get();current.set("new-fixture");return observed;});
        when(redis.<Long>getBucket(TokenUtil.getTokenCacheKey("old-fixture"))).thenReturn(oldToken);when(oldToken.get()).thenReturn(4365L);
        when(byUid.compareAndSet(anyString(),isNull())).thenAnswer(call->current.compareAndSet(call.getArgument(0),null));
        assertNotEquals(200,controller.edit(4365L).get("code"));assertEquals("new-fixture",current.get());
        verify(byUid).compareAndSet("old-fixture",null);verify(byUid,never()).delete();verify(oldToken,never()).delete();
        verify(redis,never()).getBucket(TokenUtil.getTokenCacheKey("new-fixture"));
    }
    @Test void actualMapperSelectAndResultSetReturnTheRealNonNullUnlockTimeWithoutConnecting() throws Exception {
        var source=mock(DataSource.class);var config=new MixunModuleConfiguration().mixunSqlSessionFactory(source).getConfiguration();
        var statement=config.getMappedStatement("com.ruoyi.mixun.mapper.UserMapper.selectUserByUserid");
        assertTrue(statement.getBoundSql(4365L).getSql().contains("unlock_time"));
        assertTrue(config.getResultMap("com.ruoyi.mixun.mapper.UserMapper.UserResult").getResultMappings().stream()
                .anyMatch(m->m.getProperty().equals("unlockTime")&&m.getColumn().equals("unlock_time")));
        ResultSet rs=mock(ResultSet.class);ResultSetMetaData meta=mock(ResultSetMetaData.class);when(rs.getMetaData()).thenReturn(meta);
        when(meta.getColumnCount()).thenReturn(2);when(meta.getColumnLabel(1)).thenReturn("uid");when(meta.getColumnLabel(2)).thenReturn("unlock_time");
        when(meta.getColumnType(1)).thenReturn(Types.BIGINT);when(meta.getColumnType(2)).thenReturn(Types.TIMESTAMP);
        when(meta.getColumnClassName(1)).thenReturn(Long.class.getName());when(meta.getColumnClassName(2)).thenReturn(Timestamp.class.getName());
        Timestamp expected=Timestamp.valueOf("2026-12-07 08:09:10");when(rs.next()).thenReturn(true,false);when(rs.getLong("uid")).thenReturn(4365L);when(rs.getTimestamp("unlock_time")).thenReturn(expected);
        Statement jdbc=mock(Statement.class);Connection connection=mock(Connection.class);DatabaseMetaData dbMeta=mock(DatabaseMetaData.class);
        when(jdbc.getResultSet()).thenReturn(rs);when(jdbc.getConnection()).thenReturn(connection);when(connection.getMetaData()).thenReturn(dbMeta);
        var handler=new org.apache.ibatis.executor.resultset.DefaultResultSetHandler(mock(org.apache.ibatis.executor.Executor.class),statement,null,null,statement.getBoundSql(4365L),org.apache.ibatis.session.RowBounds.DEFAULT);
        var rows=handler.handleResultSets(jdbc);assertEquals(1,rows.size());User user=(User)rows.get(0);
        assertEquals(4365L,user.getUid());assertNotNull(user.getUnlockTime());assertEquals(expected.getTime(),user.getUnlockTime().getTime());
        verify(source,never()).getConnection();
    }
}
