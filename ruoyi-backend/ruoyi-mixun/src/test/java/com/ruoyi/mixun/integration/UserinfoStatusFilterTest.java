package com.ruoyi.mixun.integration;

import javax.sql.DataSource;
import com.ruoyi.mixun.model.Userinfo;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 解析真实Mapper动态SQL，不连接数据库、不以复制的SQL替代实际查询。 */
class UserinfoStatusFilterTest {
    private static DataSource source;
    private static SqlSessionFactory factory;
    @BeforeAll static void mapper() throws Exception {
        source=mock(DataSource.class);
        factory=new MixunModuleConfiguration().mixunSqlSessionFactory(source);
    }
    @AfterAll static void noDatabaseAccess() throws Exception { verify(source,never()).getConnection(); }
    private BoundSql query(Integer status) {
        Userinfo user=new Userinfo();user.setUserStatus(status);
        return factory.getConfiguration().getMappedStatement("com.ruoyi.mixun.mapper.UserinfoMapper.selectUserinfoList").getBoundSql(user);
    }
    @Test void zeroClosedStatusRemainsAnExplicitFilter() {
        BoundSql sql=query(0);
        assertTrue(sql.getSql().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT).contains("where user_status = ?"));
        assertEquals(0,((Userinfo)sql.getParameterObject()).getUserStatus());
        assertEquals(1,sql.getParameterMappings().stream().filter(p->p.getProperty().equals("userStatus")).count());
    }
    @Test void oneOpenStatusRemainsAnExplicitFilter() {
        BoundSql sql=query(1);
        assertTrue(sql.getSql().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT).contains("where user_status = ?"));
        assertEquals(1,((Userinfo)sql.getParameterObject()).getUserStatus());
        assertEquals(1,sql.getParameterMappings().stream().filter(p->p.getProperty().equals("userStatus")).count());
    }
    @Test void clearedStatusDoesNotProduceAnyStatusPredicate() {
        BoundSql sql=query(null);
        assertFalse(sql.getSql().toLowerCase(Locale.ROOT).contains("where"));
        assertTrue(sql.getParameterMappings().isEmpty());
    }
}
