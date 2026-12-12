from pathlib import Path
import json, zipfile, importlib.util, re
root=Path(__file__).parent
java=root/'src/main/java'
p=java/'com/yupi/yuaiagent/knowflow/erp/product/config/ErpMybatisPlusConfig.java'
p.write_text('''package com.yupi.yuaiagent.knowflow.erp.product.config;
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
@Configuration
@MapperScan(basePackages="com.yupi.yuaiagent.knowflow.erp", annotationClass=org.apache.ibatis.annotations.Mapper.class,
 sqlSessionFactoryRef="erpSqlSessionFactory", nameGenerator=org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class)
public class ErpMybatisPlusConfig {
 @Bean(name="erpDataSource")
 public DataSource erpDataSource(@Qualifier("dynamicDataSource") DataSource existing) { return existing; }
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
''',encoding='utf-8')
for p in (java/'com/yupi/yuaiagent/knowflow').rglob('*.java'):
 s=p.read_text(encoding='utf-8')
 if p.name=='KnowFlowDatabaseService.java':
  s=s.replace('KnowFlowDatabaseService(JdbcTemplate jdbcTemplate', 'KnowFlowDatabaseService(@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate')
 if p.name=='KnowFlowSchemaInitializer.java': s=s.replace('@Qualifier("dataSource")','@Qualifier("knowflowKnowledgeDataSource")')
 p.write_text(s,encoding='utf-8')
zip_path=Path(r'C:\Users\admin\Downloads\yu-ai-agent-master.zip')
with zipfile.ZipFile(zip_path) as z:
 name=next(n for n in z.namelist() if n.endswith('/demo/invoke/OllamaAiInvoke.java'))
 s=z.read(name).decode('utf-8-sig').replace('org.springframework.ai','cn.knowflow.vendor.springai')
 p=java/'com/yupi/yuaiagent/demo/invoke/OllamaAiInvoke.java';p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
# 统一用来源保全流程的脱敏函数。仅打印路径/计数，不打印秘密。
helper=root.parents[1]/'scripts/knowflow/preserve_sources.py'
if helper.exists():
 spec=importlib.util.spec_from_file_location('kf_sources',helper);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
 sanitized=[]
 for p in root.rglob('*'):
  if p.is_file() and p.suffix in ('.java','.json','.xml','.sql','.properties','.md') and not any(x in p.parts for x in ('target','ai-compat')):
   raw=p.read_bytes();data,count=m.sanitize(p.relative_to(root).as_posix(),raw)
   if count: p.write_bytes(data);sanitized.append({'path':str(p),'redactions':count})
 print(json.dumps({'sanitized':sanitized},ensure_ascii=False))
print('datasource + latest Ollama adaptations written')
