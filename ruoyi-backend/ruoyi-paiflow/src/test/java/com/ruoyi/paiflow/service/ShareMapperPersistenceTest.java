package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.ShareMapper;
import java.nio.file.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class ShareMapperPersistenceTest {
    public static Timestamp utcNow(){return Timestamp.from(Instant.now());}
    @Test void encryptedTokenBytesRoundTripAndExpiredOrOldVersionsDoNotConsumeActiveBudget() throws Exception {
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try(var schema=data.getConnection()){
            try(var ddl=schema.createStatement()){
                ddl.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.ShareMapperPersistenceTest.utcNow'");
                var sql=Files.readString(Path.of("sql/041-paiflow-share.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");
                for(String statement:sql.split(";"))if(!statement.isBlank())ddl.execute(statement);
            }
            var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));
            try(var input=getClass().getResourceAsStream("/mapper/paiflow/ShareMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"ShareMapper.xml",config.getSqlFragments()).parse();}
            try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
                var mapper=session.getMapper(ShareMapper.class);var row=new LinkedHashMap<String,Object>();
                row.put("id","share-1");row.put("spaceId",8L);row.put("ownerUserId",1L);row.put("agentId",9L);row.put("agentRevision",2L);
                row.put("tokenHash","a".repeat(64));row.put("allowedUserIdsJson","[1,2]");row.put("encryptionKeyId","key-1");row.put("tokenNonce",new byte[]{1,2,3});row.put("tokenCiphertext",new byte[]{4,5,6});row.put("expiresAt",LocalDateTime.now(ZoneOffset.UTC).plusDays(1));
                assertEquals(1,mapper.insert(row));var saved=mapper.find("share-1");
                assertArrayEquals((byte[])row.get("tokenNonce"),(byte[])saved.get("tokenNonce"));assertArrayEquals((byte[])row.get("tokenCiphertext"),(byte[])saved.get("tokenCiphertext"));
                assertEquals("[1,2]",saved.get("allowedUserIdsJson"));assertTrue(saved.get("expiresAt") instanceof LocalDateTime);
                assertEquals("share-1",mapper.byHash("a".repeat(64)).get("id"));assertNull(mapper.byHash("b".repeat(64)));
                assertEquals(1,mapper.active(8,1,9,2).size());assertEquals(0,mapper.active(8,1,9,3).size());assertEquals(0,mapper.active(8,2,9,2).size());
                assertEquals(0,mapper.revoke("share-1",4));assertEquals(1,mapper.revoke("share-1",0));session.clearCache();assertEquals(0,mapper.active(8,1,9,2).size());
                row.put("id","expired");row.put("tokenHash","c".repeat(64));row.put("expiresAt",LocalDateTime.of(2000,1,1,0,0));assertEquals(1,mapper.insert(row));assertEquals(0,mapper.active(8,1,9,2).size());
            }
        }
    }
}
