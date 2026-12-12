package com.ruoyi.mixun.integration;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.github.pagehelper.PageInterceptor;
import com.github.pagehelper.autoconfigure.PageHelperStandardProperties;
import org.springframework.beans.factory.ObjectProvider;
import java.util.Properties;

/** 共用平台DataSource，以独立MP工厂隔离实体别名、SQL与拦截器。 */
@Configuration("mixun.moduleConfiguration")
@MixunEnabled
@MapperScan(basePackages={"com.ruoyi.mixun.mapper","com.ruoyi.mixun.chat.mapper"}, sqlSessionFactoryRef="mixunSqlSessionFactory", nameGenerator=org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class)
public class MixunModuleConfiguration {
    @Bean(name="mixunSqlSessionFactory",defaultCandidate=false)
    public SqlSessionFactory mixunSqlSessionFactory(@Qualifier("mixunDataSource") DataSource dataSource,
            ObjectProvider<PageHelperStandardProperties> pageHelperProperties) throws Exception {
        return createFactory(dataSource, pageHelperProperties.getIfAvailable());
    }

    /** 保持既有隔离Mapper契约检查的直接构造入口，不注册第二个Bean。 */
    public SqlSessionFactory mixunSqlSessionFactory(DataSource dataSource) throws Exception {
        return createFactory(dataSource, null);
    }

    private SqlSessionFactory createFactory(DataSource dataSource, PageHelperStandardProperties configured) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        factory.setConfiguration(configuration);
        factory.setTypeAliasesPackage("com.ruoyi.mixun.model");
        MybatisPlusInterceptor interceptor=new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        // 非默认工厂不会进入PageHelper自动装配的未限定工厂集合，管理端startPage须在本工厂显式接入。
        // MP分页继续服务原IPage调用；PageHelper仅处理当前线程显式startPage的查询。
        Properties properties = new Properties();
        if (configured != null) properties.putAll(configured.getProperties());
        properties.putIfAbsent("helperDialect", "mysql");
        PageInterceptor adminPagination = new PageInterceptor();
        adminPagination.setProperties(properties);
        factory.setPlugins(interceptor, adminPagination);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mixun-mapper/**/*.xml"));
        return factory.getObject();
    }
}
