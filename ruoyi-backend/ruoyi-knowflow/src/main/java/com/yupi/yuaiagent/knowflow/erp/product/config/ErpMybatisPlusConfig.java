package com.yupi.yuaiagent.knowflow.erp.product.config;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
/** 沿用若依连接，独立Mapper工厂；不覆盖主数据源或平台事务。 */
@org.springframework.context.annotation.Lazy
@Configuration
@MapperScan(basePackages="com.yupi.yuaiagent.knowflow.erp", annotationClass=org.apache.ibatis.annotations.Mapper.class,
 sqlSessionFactoryRef="erpSqlSessionFactory", nameGenerator=org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class)
public class ErpMybatisPlusConfig {
 @Bean(name="erpDataSource", destroyMethod="")
 public DataSource erpDataSource(@Qualifier("dynamicDataSource") DataSource existing,
   @org.springframework.beans.factory.annotation.Value("${knowflow.erp.datasource-key:}") String key) {
  if (key.isBlank()) throw new IllegalStateException("须显式选择已核实属于原ERP库的若依注册数据源knowflow.erp.datasource-key");
  if (!(existing instanceof org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource routing)) {
   throw new IllegalStateException("平台数据源不支持已注册连接查找");
  }
  DataSource selected = routing.getResolvedDataSources().get(key);
  if (selected == null) throw new IllegalStateException("ERP数据源key未在若依注册，禁止回退MASTER");
  return selected;
 }
 @Bean(name="erpSqlSessionFactory")
 public SqlSessionFactory erpSqlSessionFactory(@Qualifier("erpDataSource") DataSource source) throws Exception {
  MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();factory.setDataSource(source);
  MybatisConfiguration configuration = new MybatisConfiguration();configuration.setMapUnderscoreToCamelCase(true);configuration.setCacheEnabled(false);factory.setConfiguration(configuration);
  GlobalConfig global = new GlobalConfig();GlobalConfig.DbConfig db = new GlobalConfig.DbConfig();db.setIdType(com.baomidou.mybatisplus.annotation.IdType.AUTO);global.setDbConfig(db);factory.setGlobalConfig(global);
  return factory.getObject();
 }
 @Bean(name="erpTransactionManager")
 public PlatformTransactionManager erpTransactionManager(@Qualifier("erpDataSource") DataSource source) { return new DataSourceTransactionManager(source); }
}
