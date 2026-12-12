package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.ModelMapper;
import java.nio.file.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
/** 原Worker生产闭环共用真实模型Mapper/当前版本；只有本地ProfilePort为显式隔离批准，无模型HTTP。 */
final class ProductionModelResources {
 record Installed(ModelMapper mapper,ModelRuntimeCatalog catalog,long modelId,ModelRuntimeCatalog.FixedModel fixed){}
 static Installed install(StaticQuestionAnswerTestFixture f,String domain,String...additionalPermissions)throws Exception{
  try(var sql=f.schema.createStatement()){String ddl=Files.readString(Path.of("sql","009-paiflow-model.sql")).replaceAll("(?m)^--.*$","").replace(" STORED","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String statement:ddl.split(";"))if(!statement.isBlank())sql.execute(statement);var permissions=new ArrayList<String>();permissions.add("paiflow:model:query");permissions.addAll(List.of(additionalPermissions));int id=300;for(String permission:permissions){sql.execute("INSERT INTO sys_menu VALUES("+id+",'"+permission+"','0')");sql.execute("INSERT INTO sys_role_menu VALUES(88,"+id+")");id++;}}
  ((LoginUser)SecurityContextHolder.getContext().getAuthentication().getPrincipal()).setPermissions(f.permissions.getMenuPermission(f.users.selectUserById(42L)));
  var configuration=f.sessions.getConfiguration();try(var xml=ProductionModelResources.class.getResourceAsStream("/mapper/paiflow/ModelMapper.xml")){new XMLMapperBuilder(xml,configuration,"ModelMapper",configuration.getSqlFragments()).parse();}var mapper=f.sessions.getMapper(ModelMapper.class);
  var record=new ModelRecord();record.setSpaceId(f.space);record.setOwnerUserId(42L);record.setName("original-engine-model-"+UUID.randomUUID());record.setRevision(0L);record.setType(1);record.setEnabled(1);record.setState("VALIDATED");record.setConfigurationJson(JSONObject.of("modelName","隔离固定模型","domain",domain,"provider","openai-compatible","endpoint","https://model-fixture.invalid/v1/chat/completions","credentialRef","env:ISOLATED_REFERENCE").toJSONString());record.setCandidateHash("a".repeat(64));record.setCredentialVersion("fixture-ref-v1");record.setReceiptJson("{\"explicitLocalFixture\":true}");record.setCreateBy("fixture");record.setUpdateBy("fixture");assertEquals(1,mapper.insert(record));
  var version=new ModelVersionRecord();version.setModelId(record.getId());version.setSpaceId(record.getSpaceId());version.setOwnerUserId(record.getOwnerUserId());version.setRevision(record.getRevision());version.setType(record.getType());version.setEnabled(record.getEnabled());version.setState(record.getState());version.setConfigurationJson(record.getConfigurationJson());version.setCandidateHash(record.getCandidateHash());version.setCredentialVersion(record.getCredentialVersion());version.setReceiptJson(record.getReceiptJson());version.setCreateBy("fixture");assertEquals(1,mapper.insertVersion(version));assertEquals(1,mapper.selectVersion(record.getId(),record.getRevision(),version.getId()));
  var catalog=new ModelRuntimeCatalog(mapper,f.spaces,f.access,f.users,f.permissions);catalog.useCurrentSession(f.sessions);var beans=new StaticListableBeanFactory();beans.addBean("explicit-isolated-profile",(ModelRuntimeCatalog.ProfilePort)source->new ModelRuntimeCatalog.RuntimeProfile(source.sourceFingerprint(),"openai",Set.of("chat")));catalog.useProfiles(beans.getBeanProvider(ModelRuntimeCatalog.ProfilePort.class));var fixed=catalog.bindSelectedCurrent(f.space,record.getId());f.workflows.useModelCatalogs(beansFor(catalog));return new Installed(mapper,catalog,record.getId(),fixed);
 }
 private static <T>org.springframework.beans.factory.ObjectProvider<T> beansFor(T value){var beans=new StaticListableBeanFactory();beans.addBean("fixture",value);return (org.springframework.beans.factory.ObjectProvider<T>)(org.springframework.beans.factory.ObjectProvider<?>)beans.getBeanProvider(value.getClass());}
}
