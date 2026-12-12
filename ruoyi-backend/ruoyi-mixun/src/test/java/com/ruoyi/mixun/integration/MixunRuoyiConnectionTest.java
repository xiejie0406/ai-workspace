package com.ruoyi.mixun.integration;

import java.util.Map;
import javax.sql.DataSource;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MixunRuoyiConnectionTest {
    private static final String URL="jdbc:mysql://localhost:3306/ry-vue?useSSL=false";
    private static HikariDataSource pool(String url){var pool=mock(HikariDataSource.class);when(pool.getJdbcUrl()).thenReturn(url);return pool;}
    private static AbstractRoutingDataSource routing(DataSource master,DataSource slave){
        var source=new AbstractRoutingDataSource(){protected Object determineCurrentLookupKey(){return null;}};
        source.setDefaultTargetDataSource(master);source.setTargetDataSources(slave==null?Map.of("MASTER",master):Map.of("MASTER",master,"SLAVE",slave));source.afterPropertiesSet();return source;
    }
    @Test void approvedRuoyiModeBindsAllPrivateClientsToExistingDynamicSourceWithoutConnection() throws Exception {
        var master=pool(URL);var dynamic=routing(master,null);
        new ApplicationContextRunner().withUserConfiguration(MixunDatabaseConfiguration.class,MixunModuleConfiguration.class)
            .withBean("dynamicDataSource",AbstractRoutingDataSource.class,()->dynamic)
            .withPropertyValues("mixun.enabled=true","mixun.database.source=ruoyi","mixun.database.schema=ry-vue","spring.datasource.druid.master.url="+URL)
            .run(context->{assertNull(context.getStartupFailure());assertSame(dynamic,context.getBean("mixunBusinessDataSource"));assertSame(dynamic,context.getBean("mixunJdbcTemplate",JdbcTemplate.class).getDataSource());assertSame(dynamic,context.getBean("mixunTransactionManager",DataSourceTransactionManager.class).getDataSource());assertSame(dynamic,context.getBean("mixunSqlSessionFactory",SqlSessionFactory.class).getConfiguration().getEnvironment().getDataSource());assertTrue(context.getBeansOfType(HikariDataSource.class).isEmpty());});
        verify(master,never()).getConnection();verify(master,never()).close();
    }
    @Test void rejectsWrongSchemaConfiguredMismatchAndForeignSlave() {
        var master=pool(URL);var dynamic=routing(master,null);
        assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifyRuoyiSource(dynamic,"mixun",URL));
        assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifyRuoyiSource(dynamic,"ry-vue","jdbc:mysql://other:3306/ry-vue"));
        assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifyRuoyiSource(routing(master,pool("jdbc:mysql://localhost:3306/other")),"ry-vue",URL));
        assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifyRuoyiSource(master,"ry-vue",URL));
        assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifySchema(URL,"ry-vue"));
    }
}
