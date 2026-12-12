package com.ruoyi.medical.app;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.config.RuoYiConfig;
import java.util.Base64;
import java.nio.file.Path;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class MedicalUploadValidationTest {
    @TempDir Path temporary;
    @Test void rejectsExecutableDisguisedAsImage() {
        var file=new MockMultipartFile("file","test.png","image/png","<script>alert(1)</script>".getBytes());
        assertThatThrownBy(()->MedicalUploadController.validateImage(file)).isInstanceOf(ServiceException.class);
    }
    @Test void rejectsOversizeBeforeReadingBytes() throws Exception {
        MultipartFile file=mock(MultipartFile.class);when(file.getSize()).thenReturn(MedicalUploadController.MAX_BYTES+1);
        assertThatThrownBy(()->MedicalUploadController.validateImage(file)).isInstanceOf(ServiceException.class);
        verify(file,never()).getInputStream();
    }
    @Test void acceptsPngAndRejectsMismatchedMime() throws Exception {
        byte[] png=Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a2j8AAAAASUVORK5CYII=");
        assertThat(MedicalUploadController.validateImage(new MockMultipartFile("file","test.png","image/png",png))).isEqualTo("png");
        assertThatThrownBy(()->MedicalUploadController.validateImage(new MockMultipartFile("file","test.png","text/html",png)))
            .isInstanceOf(ServiceException.class).hasMessageContaining("MIME");
    }
    @Test void acceptsOnlyTheCurrentOwnersPrivateAttachmentWithoutFetchingAnyRemoteHost() throws Exception {
        new RuoYiConfig().setProfile(temporary.resolve("profile").toString());
        String name="0123456789abcdef0123456789abcdef.png";
        Path folder=MedicalUploadController.privateRoot().resolve("9");
        Files.createDirectories(folder);Files.write(folder.resolve(name),new byte[]{1});
        String reference="https://example.invalid/medical/app/uploads/image/"+name;
        assertThat(MedicalUploadController.ownedImageReference(reference,9L)).isEqualTo("/medical/app/uploads/image/"+name);
        assertThatThrownBy(()->MedicalUploadController.ownedImageReference(reference,10L))
            .isInstanceOf(ServiceException.class).hasMessageContaining("不属于");
        assertThatThrownBy(()->MedicalUploadController.ownedImageReference("/medical/app/uploads/image/../../file.png",9L))
            .isInstanceOf(ServiceException.class);
    }
}
