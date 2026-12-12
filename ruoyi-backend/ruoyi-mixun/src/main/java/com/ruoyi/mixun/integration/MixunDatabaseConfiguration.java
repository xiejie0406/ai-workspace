package com.ruoyi.mixun.integration;
import javax.sql.DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/** 显式接入已批准的既有连接；不建库、不初始化、不隐式回退。 */
@Configuration("mixun.databaseConfiguration") @MixunEnabled
public class MixunDatabaseConfiguration {
    @Bean(name="mixunBusinessDataSource",destroyMethod="close",defaultCandidate=false)
    @ConditionalOnProperty(prefix="mixun.database",name="source",havingValue="configured",matchIfMissing=true)
    HikariDataSource configuredBusinessSource(Environment env) {
        String url=required(env,"mixun.database.url"),schema=required(env,"mixun.database.schema");
        verifySchema(url,schema);
        HikariConfig config=new HikariConfig();config.setJdbcUrl(url);config.setUsername(required(env,"mixun.database.username"));config.setPassword(required(env,"mixun.database.password"));
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");config.setPoolName("mixun-business");config.setMaximumPoolSize(8);config.setMinimumIdle(0);config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }
    @Bean(name="mixunBusinessDataSource",destroyMethod="",defaultCandidate=false)
    @ConditionalOnProperty(prefix="mixun.database",name="source",havingValue="ruoyi")
    DataSource ruoyiBusinessSource(@Qualifier("dynamicDataSource") DataSource platform,Environment env){
        verifyRuoyiSource(platform,required(env,"mixun.database.schema"),required(env,"spring.datasource.druid.master.url"));
        return platform;
    }
    @Bean(name="mixunDataSource",destroyMethod="",defaultCandidate=false)
    DataSource checkedSource(@Qualifier("mixunBusinessDataSource") DataSource source,Environment env){
        if("ruoyi".equals(env.getProperty("mixun.database.source")))verifyRuoyiSource(source,required(env,"mixun.database.schema"),required(env,"spring.datasource.druid.master.url"));
        else verifySchema(jdbcUrl(source),required(env,"mixun.database.schema"));
        return source;
    }
    @Bean(name="mixunJdbcTemplate",defaultCandidate=false) JdbcTemplate jdbc(@Qualifier("mixunDataSource") DataSource source){return new JdbcTemplate(source);}
    @Bean(name="mixunTransactionManager",defaultCandidate=false) DataSourceTransactionManager transactions(@Qualifier("mixunDataSource") DataSource source){return new DataSourceTransactionManager(source);}
    private static String required(Environment env,String key){String value=env.getProperty(key);if(value==null||value.isBlank())throw new IllegalStateException("密询业务连接缺少显式配置："+key);return value;}
    static void verifyRuoyiSource(DataSource source,String schema,String platformUrl){
        if(!"ry-vue".equals(schema))throw new IllegalStateException("若依共享库模式必须显式选择已批准的ry-vue");
        verifyUrl(platformUrl,schema);
        if(!(source instanceof AbstractRoutingDataSource routing))throw new IllegalStateException("若依模式必须复用既有dynamicDataSource，不创建替代连接");
        DataSource master=routing.getResolvedDefaultDataSource();
        if(master==null||!platformUrl.equals(jdbcUrl(master)))throw new IllegalStateException("若依默认连接与平台配置不一致，拒绝启动");
        for(DataSource target:routing.getResolvedDataSources().values())verifyUrl(jdbcUrl(target),schema);
    }
    private static String jdbcUrl(DataSource source){
        for(String method:new String[]{"getJdbcUrl","getUrl"})try{Object value=source.getClass().getMethod(method).invoke(source);if(value instanceof String url)return url;}catch(ReflectiveOperationException ignored){}
        return null;
    }
    public static void verifySchema(String url,String schema){
        if(schema==null||!(schema.equals("mixun")||schema.equals("mixun_test")))throw new IllegalStateException("必须明确接入已核对的既有密询业务库，禁止回退平台库");
        verifyUrl(url,schema);
    }
    private static void verifyUrl(String url,String schema){
        if(url==null)throw new IllegalStateException("无法核对密询数据源URL，拒绝启动业务连接");
        var match=java.util.regex.Pattern.compile("^jdbc:mysql://[^/]+/([^?;]+)(?:[?;].*)?$").matcher(url);
        if(!match.matches()||!schema.equals(match.group(1)))throw new IllegalStateException("密询URL库名与显式业务库不一致，拒绝启动");
    }
}
