package com.ruoyi.mixun.integration;

import java.util.*;
import java.util.stream.LongStream;
import javax.sql.DataSource;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInterceptor;
import com.github.pagehelper.autoconfigure.PageHelperAutoConfiguration;
import com.github.pagehelper.autoconfigure.PageHelperProperties;
import com.github.pagehelper.autoconfigure.PageHelperStandardProperties;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.*;
import org.apache.ibatis.session.*;
import org.apache.ibatis.session.defaults.DefaultSqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class MixunPaginationCompatibilityTest {
    @org.springframework.context.annotation.Configuration(proxyBeanMethods=false)
    static class PlatformFixture {
        @Bean SqlSessionFactory platformSqlSessionFactory(){return new DefaultSqlSessionFactory(new Configuration());}
        @Bean PageHelperStandardProperties pageHelperStandardProperties(){
            PageHelperProperties properties=new PageHelperProperties(); properties.setProperty("helperDialect","mysql");
            return new PageHelperStandardProperties(properties);
        }
        @Bean FactoryCandidates factoryCandidates(List<SqlSessionFactory> factories){return new FactoryCandidates(factories);}
        @Bean PageHelperAutoConfiguration platformPageHelper(List<SqlSessionFactory> factories,PageHelperStandardProperties properties){
            return new PageHelperAutoConfiguration(factories,properties);
        }
    }
    record FactoryCandidates(List<SqlSessionFactory> factories){}
    private ApplicationContextRunner runner(DataSource source){
        return new ApplicationContextRunner().withUserConfiguration(PlatformFixture.class,MixunModuleConfiguration.class)
            .withBean("mixunDataSource",DataSource.class,()->source);
    }
    @Test void actualSpringCandidatesExcludePrivateFactoryAndEachFactoryGetsExactlyOnePageHelper() throws Exception {
        DataSource source=mock(DataSource.class);
        runner(source).withPropertyValues("mixun.enabled=true").run(context->{
            assertNull(context.getStartupFailure());
            SqlSessionFactory platform=context.getBean("platformSqlSessionFactory",SqlSessionFactory.class);
            SqlSessionFactory business=context.getBean("mixunSqlSessionFactory",SqlSessionFactory.class);
            assertEquals(List.of(platform),context.getBean(FactoryCandidates.class).factories());
            assertEquals(1,platform.getConfiguration().getInterceptors().stream().filter(PageInterceptor.class::isInstance).count());
            assertEquals(1,business.getConfiguration().getInterceptors().stream().filter(PageInterceptor.class::isInstance).count());
            assertEquals(2,business.getConfiguration().getInterceptors().size());
        });
        verify(source,never()).getConnection();
    }
    @Test void pageHelperProducesSeparateTenRowPagesAndFullCountWhilePlainQueriesStayUnpaged() throws Exception {
        DataSource source=mock(DataSource.class);
        runner(source).withPropertyValues("mixun.enabled=true").run(context->{
            Configuration configuration=context.getBean("mixunSqlSessionFactory",SqlSessionFactory.class).getConfiguration();
            var statement=new MappedStatement.Builder(configuration,"synthetic.members",new org.apache.ibatis.builder.StaticSqlSource(configuration,"SELECT uid FROM synthetic_member ORDER BY uid"),SqlCommandType.SELECT)
                .resultMaps(List.of(new ResultMap.Builder(configuration,"ids",Long.class,List.of()).build())).build();
            Executor delegate=mock(Executor.class); List<String> executedSql=new ArrayList<>();
            when(delegate.createCacheKey(any(),any(),any(),any())).thenReturn(new CacheKey());
            when(delegate.query(any(MappedStatement.class),any(),any(RowBounds.class),nullable(ResultHandler.class),any(CacheKey.class),any(BoundSql.class))).thenAnswer(invocation->{
                String sql=((BoundSql)invocation.getArgument(5)).getSql(); executedSql.add(sql);
                if(((MappedStatement)invocation.getArgument(0)).getId().endsWith("_COUNT"))return List.of(379L);
                Page<?> page=PageHelper.getLocalPage();
                if(page==null){
                    assertFalse(sql.toUpperCase(Locale.ROOT).contains("LIMIT"),"无startPage时MP仍可转到六参Executor，原SQL必须保持无分页");
                    return List.of(999L);
                }
                assertTrue(sql.toUpperCase(Locale.ROOT).contains("LIMIT"),sql);
                return LongStream.range(page.getStartRow()+1,page.getStartRow()+11).boxed().toList();
            });
            when(delegate.query(any(MappedStatement.class),any(),any(RowBounds.class),nullable(ResultHandler.class))).thenReturn(List.of(999L));
            Executor executor=delegate;
            for(var plugin:configuration.getInterceptors())executor=(Executor)plugin.plugin(executor);
            try {
                for(int number=1;number<=2;number++){
                    PageHelper.startPage(number,10);List<Long> values=executor.query(statement,null,RowBounds.DEFAULT,null);
                    assertInstanceOf(Page.class,values);assertEquals(379,((Page<?>)values).getTotal());assertEquals(10,values.size());assertEquals((long)(number-1)*10+1,values.get(0).longValue());assertNull(PageHelper.getLocalPage());
                }
                assertEquals(4,executedSql.size());assertEquals(List.of(999L),executor.query(statement,null,RowBounds.DEFAULT,null));
                assertEquals(5,executedSql.size());
            } finally { PageHelper.clearPage(); }
        });
        verify(source,never()).getConnection();
    }
    @Test void disabledModuleDoesNotAddItsFactoryOrModifyPlatformInterceptorCount() throws Exception {
        DataSource source=mock(DataSource.class);
        runner(source).withPropertyValues("mixun.enabled=false").run(context->{
            assertNull(context.getStartupFailure());assertFalse(context.containsBean("mixunSqlSessionFactory"));
            assertEquals(1,context.getBean("platformSqlSessionFactory",SqlSessionFactory.class).getConfiguration().getInterceptors().size());
        });
        verify(source,never()).getConnection();
    }
}
