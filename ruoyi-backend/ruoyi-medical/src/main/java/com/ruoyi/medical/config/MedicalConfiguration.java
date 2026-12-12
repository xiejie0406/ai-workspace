package com.ruoyi.medical.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.reflection.MetaObject;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

/** 医疗业务显式使用原医疗库，不能回落到若依平台库。缺省不注册任何业务设施。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@MapperScan(basePackages={"com.ruoyi.medical.legacy.medical.mapper", "com.ruoyi.medical.legacy.uniapp.mapper"}, sqlSessionFactoryRef="medicalSqlSessionFactory")
public class MedicalConfiguration {
    @Bean(name="medicalDataSource", destroyMethod="close", defaultCandidate=false)
    public DruidDataSource medicalDataSource(@Value("${medical.datasource.url}") String url,
            @Value("${medical.datasource.username}") String username,
            @Value("${medical.datasource.password}") String password) {
        if (!url.startsWith("jdbc:mysql:")) throw new IllegalArgumentException("医疗业务必须显式配置原 MySQL 数据库");
        DruidDataSource ds = new DruidDataSource();
        ds.setUrl(url); ds.setUsername(username); ds.setPassword(password);
        ds.setInitialSize(0); ds.setMinIdle(0); ds.setMaxActive(8);
        return ds;
    }
    @Bean(defaultCandidate=false)
    public SqlSessionFactory medicalSqlSessionFactory(@Qualifier("medicalDataSource") DataSource ds) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(ds);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        factory.setConfiguration(configuration);
        GlobalConfig global=new GlobalConfig();
        global.setDbConfig(new GlobalConfig.DbConfig());
        global.setMetaObjectHandler(new MetaObjectHandler() {
            public void insertFill(MetaObject object) {
                strictInsertFill(object,"createTime",java.util.Date.class,new java.util.Date());
                strictInsertFill(object,"updateTime",java.util.Date.class,new java.util.Date());
            }
            public void updateFill(MetaObject object) {strictUpdateFill(object,"updateTime",java.util.Date.class,new java.util.Date());}
        });
        factory.setGlobalConfig(global);
        MybatisPlusInterceptor interceptor=new MybatisPlusInterceptor();
        PaginationInnerInterceptor pagination=new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(500L);
        interceptor.addInnerInterceptor(pagination);
        factory.setPlugins(interceptor);
        var businessResources=new ArrayList<Resource>();
        var namespacePattern=Pattern.compile("<mapper\\s+namespace=\"([^\"]+)\"");
        for(Resource resource:new PathMatchingResourcePatternResolver().getResources("classpath*:medical-legacy/**/*.xml")) {
            String xml;
            try(var input=resource.getInputStream()) {xml=new String(input.readAllBytes(),StandardCharsets.UTF_8);}
            var match=namespacePattern.matcher(xml);
            if(match.find()) {
                String namespace=match.group(1);
                if((namespace.startsWith("com.ruoyi.medical.legacy.medical.mapper.") || namespace.startsWith("com.ruoyi.medical.legacy.uniapp.mapper."))
                        && !namespace.endsWith(".SysLoginLogMapper")) businessResources.add(resource);
            }
        }
        factory.setMapperLocations(businessResources.toArray(Resource[]::new));
        return factory.getObject();
    }
    @Bean(defaultCandidate=false)
    public DataSourceTransactionManager medicalTransactionManager(@Qualifier("medicalDataSource") DataSource ds) {
        return new DataSourceTransactionManager(ds);
    }
}
