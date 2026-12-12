package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.AgentPromptTemplateMapper;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/** 同一中心提示表kind3、真实Mapper及原6条官方正文；旧适配模型不转换为当前运行许可。 */
class AgentPromptTemplateTest extends StaticQuestionAnswerTestFixture {
    AgentPromptTemplateService templates;JSONArray records;
    @BeforeEach void templateSetup()throws Exception{
        try(var statement=schema.createStatement()){
            String ddl=Files.readString(Path.of("sql/023-paiflow-prompts.sql")).replaceAll("(?m)^--.*$","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci","");for(String sql:ddl.split(";"))if(!sql.isBlank())statement.execute(sql);
            String extension=Files.readString(Path.of("sql/052-paiflow-agent-prompt-templates.sql")).split("INSERT IGNORE INTO",2)[0].replaceAll("(?m)^--.*$","").replace("DROP CHECK","DROP CONSTRAINT");for(String sql:extension.split(";"))if(!sql.isBlank())statement.execute(sql);
        }
        try(var in=getClass().getResourceAsStream("/paiflow/agent-prompt-source.json")){records=JSON.parseObject(new String(in.readAllBytes(),StandardCharsets.UTF_8)).getJSONArray("records");}
        try(var insert=schema.prepareStatement("INSERT INTO paiflow_prompt(space_id,owner_user_id,group_id,revision,name,prompt_key,payload_json,kind,official,deleted,create_by,update_by,create_time,update_time) VALUES(NULL,0,NULL,0,?,?,?,3,1,0,'upstream-source','upstream-source',?,?)")){
            for(Object raw:records){var r=(JSONObject)raw;var payload=new JSONObject(r);payload.put("sourceTemplateId",r.get("id"));payload.put("sourceUid",r.get("uid"));payload.put("sourceKind","original-agent-prompt");insert.setString(1,r.getString("name"));insert.setString(2,"original-agent-prompt:"+r.get("id"));insert.setString(3,payload.toJSONString(JSONWriter.Feature.WriteMapNullValue));insert.setTimestamp(4,Timestamp.valueOf(LocalDateTime.parse(r.getString("createdTime").replace(' ','T'))));insert.setTimestamp(5,Timestamp.valueOf(LocalDateTime.parse(r.getString("updatedTime").replace(' ','T'))));insert.executeUpdate();}
        }
        var config=sessions.getConfiguration();try(var xml=getClass().getResourceAsStream("/mapper/paiflow/AgentPromptTemplateMapper.xml")){new XMLMapperBuilder(xml,config,"AgentPromptTemplateMapper",config.getSqlFragments()).parse();}templates=new AgentPromptTemplateService(sessions.getMapper(AgentPromptTemplateMapper.class),access);
    }
    @Test void allSixOriginalOfficialBodiesAndAdaptationMetadataArePreservedWithoutAuthorization(){var response=templates.list(1,999,null);assertEquals(6,response.getIntValue("totalCount"));for(Object raw:response.getJSONArray("pageData")){var view=(JSONObject)raw;var original=records.stream().map(v->(JSONObject)v).filter(row->Objects.equals(row.get("id"),view.get("sourceTemplateId"))).findFirst().orElseThrow();assertEquals(original.get("prompt"),view.get("prompt"));assertEquals(original.get("adaptationModel"),view.get("adaptationModel"));assertEquals("requires_current_selection",view.get("adaptationModelStatus"));assertEquals("-1",view.get("uid"));assertEquals(141,view.getJSONObject("jsonAdaptationModel").getIntValue("id"));assertFalse(view.containsKey("modelResourceId"));var parsed=JSON.parseObject(original.getString("prompt"));for(String key:List.of("characterSettings","thinkStep","userQuery"))assertEquals(parsed.get(key),view.get(key));}}
    @Test void originalSearchDecodeLiteralWildcardsAndRepeatedInputOrderRemain(){assertTrue(templates.list(1,999,"story").getIntValue("totalCount")>0);assertEquals(0,templates.list(1,999,"%25").getIntValue("totalCount"));assertEquals(0,templates.list(1,999,"%E").getIntValue("totalCount"));assertThrows(ServiceException.class,()->templates.list(1,999,"x".repeat(31)));assertEquals(List.of(JSONObject.of("name","a"),JSONObject.of("name","a"),JSONObject.of("name","b")),AgentPromptTemplateService.extractInputs("{{a}} {{ a }} {{ b }}"));}
    @Test void actualCentreUpdatesDeletionAndOfficialKindIsolationAreRead()throws Exception{var first=templates.list(1,2,null);assertEquals(2,first.getJSONArray("pageData").size());var second=templates.list(2,2,null);assertEquals(2,second.getJSONArray("pageData").size());assertNotEquals(first.getJSONArray("pageData").getJSONObject(0).get("id"),second.getJSONArray("pageData").getJSONObject(0).get("id"));assertEquals(1,sql("UPDATE paiflow_prompt SET deleted=1 WHERE prompt_key='original-agent-prompt:13'"));assertEquals(5,templates.list(1,999,null).getIntValue("totalCount"));assertEquals(1,sql("UPDATE paiflow_prompt SET kind=1 WHERE prompt_key='original-agent-prompt:15'"));assertEquals(4,templates.list(1,999,null).getIntValue("totalCount"));}
    @Test void revokedCurrentWorkflowPermissionCannotReadTemplates()throws Exception{revoke("paiflow:workflow:query");assertThrows(ServiceException.class,()->templates.list(1,10,null));}
}
