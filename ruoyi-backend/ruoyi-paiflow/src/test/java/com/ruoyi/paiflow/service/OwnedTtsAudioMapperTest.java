package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.ConversationAttachmentMapper;
import java.nio.file.*;
import java.sql.Timestamp;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 真实055+077 SQL/Mapper内存检查；不触及业务MySQL或启动服务。 */
public class OwnedTtsAudioMapperTest {
 public static Timestamp utcNow(){return Timestamp.from(java.time.Instant.now());}
 @Test void ownedAudioUsesExistingTableAndUniqueOperationWithExactSourceColumns()throws Exception{
  var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
  try(var schema=data.getConnection();var statement=schema.createStatement()){
   statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.OwnedTtsAudioMapperTest.utcNow'");
   for(String name:List.of("055-paiflow-conversation-attachment.sql","077-paiflow-owned-audio-operation.sql")){String sql=Files.readString(Path.of("sql",name)).replaceAll("(?m)^--.*$","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String ddl:sql.split(";"))if(!ddl.isBlank())statement.execute(ddl);}
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/ConversationAttachmentMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"ConversationAttachmentMapper.xml",config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
    var mapper=session.getMapper(ConversationAttachmentMapper.class);var row=new LinkedHashMap<String,Object>();row.put("id",UUID.randomUUID().toString());row.put("resourceId",19L);row.put("spaceId",42L);row.put("ownerUserId",7L);row.put("fileName","speech.mp3");row.put("contentType","audio/mpeg");row.put("expectedBytes",4L);row.put("actualBytes",4L);row.put("sha256","a".repeat(64));row.put("storageProfileHash","b".repeat(64));row.put("uploadKey","c".repeat(64));row.put("sourceRunId","run-one");row.put("sourceOperationId","tool-op:one");assertEquals(1,mapper.insertAudio(row));
    var saved=mapper.find((String)row.get("id"));assertEquals("UPLOADED",saved.get("state"));assertEquals("TTS_AUDIO",saved.get("businessContext"));assertEquals("run-one",saved.get("sourceRunId"));assertEquals("tool-op:one",saved.get("sourceOperationId"));assertNotNull(saved.get("expiresAt"));assertNull(saved.get("chatId"));assertEquals(saved.get("id"),mapper.resourceRequest(42,7,"TTS_AUDIO",19,"c".repeat(64)).get("id"));assertNull(mapper.resourceRequest(99,7,"TTS_AUDIO",19,"c".repeat(64)));
    row.put("id",UUID.randomUUID().toString());row.put("uploadKey","d".repeat(64));assertThrows(RuntimeException.class,()->mapper.insertAudio(row));
   }
  }
 }
}
