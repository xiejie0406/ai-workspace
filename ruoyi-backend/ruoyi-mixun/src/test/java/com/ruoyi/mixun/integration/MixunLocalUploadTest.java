package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.api.FileController;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.framework.config.ServerConfig;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;
import java.io.IOException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MixunLocalUploadTest {
    @TempDir Path directory;
    String previous;
    String previousUploadDefault;
    FileController controller;
    @BeforeEach void setup(){
        previous=RuoYiConfig.getProfile();
        previousUploadDefault=com.ruoyi.common.utils.file.FileUploadUtils.getDefaultBaseDir();
        new RuoYiConfig().setProfile(directory.toString());
        controller=new FileController();var server=mock(ServerConfig.class);when(server.getUrl()).thenReturn("http://local-upload.test:9000");ReflectionTestUtils.setField(controller,"serverConfig",server);
    }
    @AfterEach void restore(){new RuoYiConfig().setProfile(previous);com.ruoyi.common.utils.file.FileUploadUtils.setDefaultBaseDir(previousUploadDefault);}
    Authentication member(String name){return new UsernamePasswordAuthenticationToken(name,null,List.of(new SimpleGrantedAuthority("MIXUN_MEMBER")));}
    long fileCount() throws IOException {try(var files=Files.walk(directory)){return files.filter(Files::isRegularFile).count();}}
    @Test void credentialsAreValidatedBeforeAnyFileMetadataOrFilesystemUse() throws Exception {
        var file=mock(MultipartFile.class);
        assertEquals(401,controller.uploadFile(file,null).getCode());
        assertEquals(401,controller.uploadFile(file,member("mixun:0")).getCode());
        assertEquals(401,controller.uploadFile(file,member("mixun:../1")).getCode());
        assertEquals(401,controller.uploadFile(file,new UsernamePasswordAuthenticationToken("mixun:42",null,List.of(new SimpleGrantedAuthority("PLATFORM_ADMIN")))).getCode());
        verifyNoInteractions(file);assertEquals(0,fileCount());
    }
    @Test void persistsBytesInMemberDirectoryAndPreservesAvatarAndImageUrlContract() throws Exception {
        byte[] image=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/l2kAAAAASUVORK5CYII=");
        var response=controller.uploadFile(new MockMultipartFile("file","本地样本.png","image/png",image),member("mixun:42"));
        assertEquals(200,response.getCode());var data=response.getData();
        assertTrue(data.get("resourcePath").startsWith("/profile/upload/mixun/42/"),data.toString());
        assertEquals("http://local-upload.test:9000"+data.get("resourcePath"),data.get("url"));assertEquals(data.get("url"),data.get("fileName"));
        assertFalse(data.get("url").contains("本地样本"));assertFalse(data.get("url").contains("\\"));assertTrue(data.get("url").matches(".*[0-9a-f]{32}\\.png$"));
        Path file=directory.resolve(data.get("resourcePath").substring("/profile/".length()));
        assertTrue(file.normalize().startsWith(directory));assertArrayEquals(image,Files.readAllBytes(file));assertEquals(1,fileCount());
        assertEquals(directory.toString(),RuoYiConfig.getProfile());
    }
    @Test void emptyOversizedDisallowedAndUnsafeNamesNeverReturnSuccess() throws Exception {
        assertNotEquals(200,controller.uploadFile(new MockMultipartFile("file","empty.png","image/png",new byte[0]),member("mixun:42")).getCode());
        MultipartFile large=mock(MultipartFile.class);when(large.getSize()).thenReturn(10*1024*1024L+1);
        assertNotEquals(200,controller.uploadFile(large,member("mixun:42")).getCode());verify(large,never()).transferTo(any(Path.class));
        for(String name:new String[]{"image.svg","image.jsp","../image.png","folder\\image.png","x".repeat(101)+".png"}){
            assertNotEquals(200,controller.uploadFile(new MockMultipartFile("file",name,"image/png",new byte[]{1}),member("mixun:42")).getCode());
        }
        assertEquals(0,fileCount());
    }
    @Test void transferFailureDoesNotReturnAFileUrlOrFakeSuccess() throws Exception {
        var broken=new MockMultipartFile("file","broken.png","image/png",new byte[]{1}){
            @Override public void transferTo(Path dest) throws IOException {throw new IOException("synthetic-private-path-not-for-response");}
        };
        var result=controller.uploadFile(broken,member("mixun:42"));assertNotEquals(200,result.getCode());assertNull(result.getData());assertFalse(result.getMsg().contains("synthetic-private-path"));assertEquals(0,fileCount());
    }
}
