package com.ruoyi.medical.app;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.medical.legacy.system.common.Result;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;
import java.net.URI;
import javax.imageio.ImageIO;
import org.apache.commons.io.FilenameUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** 管理公开图片复用平台上传；问诊附件存于公开 profile 之外，读取也校验患者绑定。 */
@RestController
@ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class MedicalUploadController {
    static final long MAX_BYTES=8*1024*1024L;
    private static final String[] EXTENSIONS={"jpg","jpeg","png","gif","bmp"};
    private final MedicalPatientService patients;
    private final ServerConfig server;
    public MedicalUploadController(MedicalPatientService patients,ServerConfig server) {this.patients=patients;this.server=server;}

    @PostMapping("/medical/legacy/admin/system/upload/uploadImage")
    @PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
    public Result<String> uploadPublicImage(@RequestParam("uploadImage") MultipartFile file) throws Exception {
        validateImage(file);
        String path=FileUploadUtils.upload(RuoYiConfig.getUploadPath()+"/medical",file,EXTENSIONS,true);
        return Result.ok(server.getUrl()+path);
    }

    @PostMapping("/medical/legacy/admin/system/upload/uploadVideo")
    @PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
    public Result<?> uploadVideo() {
        return Result.fail().message("原接口返回云点播 playId；受管视频上传尚未接通，未上传，不用本地URL替代playId");
    }

    @PostMapping("/medical/app/uploads/image")
    @PreAuthorize("isAuthenticated()")
    public Result<String> uploadPrivateImage(@RequestParam("file") MultipartFile file) throws IOException {
        long owner=patients.legacyUserId();
        return savePrivateImage(file,owner);
    }

    @PostMapping("/medical/legacy/admin/consultation/attachment/{patientId}")
    @PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
    public Result<String> uploadConsultationImage(@PathVariable long patientId,@RequestParam("file") MultipartFile file) throws IOException {
        return savePrivateImage(file,patients.patientAttachmentOwner(patientId));
    }

    private Result<String> savePrivateImage(MultipartFile file,long owner) throws IOException {
        String extension=validateImage(file);
        String name=UUID.randomUUID().toString().replace("-","")+"."+extension;
        Path folder=privateRoot().resolve(Long.toString(owner));
        Files.createDirectories(folder);
        file.transferTo(folder.resolve(name));
        return Result.ok(server.getUrl()+"/medical/app/uploads/image/"+name);
    }

    @GetMapping("/medical/app/uploads/image/{name}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> readPrivateImage(@PathVariable String name) throws IOException {
        long owner=patients.legacyUserId();
        return imageResponse(owner,name);
    }

    @GetMapping("/medical/legacy/admin/consultation/attachment/{recordId}")
    @PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
    public ResponseEntity<byte[]> readConsultationImage(@PathVariable long recordId) throws IOException {
        var reference=patients.consultationAttachment(recordId);
        return imageResponse(((Number)reference.get("owner")).longValue(),(String)reference.get("name"));
    }

    private ResponseEntity<byte[]> imageResponse(long owner,String name) throws IOException {
        if(!name.matches("[a-f0-9]{32}\\.(jpg|jpeg|png|gif|bmp)")) throw new ServiceException("附件路径无效",400);
        Path file=privateRoot().resolve(Long.toString(owner)).resolve(name);
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)) throw new ServiceException("附件不存在或不属于当前账号",404);
        if(Files.size(file)>MAX_BYTES) throw new ServiceException("附件大小无效",400);
        String ext=FilenameUtils.getExtension(name);
        String mime=ext.equals("jpg")||ext.equals("jpeg")?"image/jpeg":"image/"+ext;
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime))
            .cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(Files.readAllBytes(file));
    }

    static String ownedImageReference(String reference,long owner) {
        if(reference==null) throw new ServiceException("问诊附件尚未上传",400);
        String path;
        try {path=URI.create(reference).getPath();} catch(IllegalArgumentException ex) {throw new ServiceException("附件引用无效",400);}
        String marker="/medical/app/uploads/image/";
        int begin=path==null?-1:path.lastIndexOf(marker);
        if(begin<0) throw new ServiceException("历史或外部图片尚未迁入私有附件存储",400);
        String name=path.substring(begin+marker.length());
        if(!name.matches("[a-f0-9]{32}\\.(jpg|jpeg|png|gif|bmp)") || owner<=0
                || !Files.isRegularFile(privateRoot().resolve(Long.toString(owner)).resolve(name),LinkOption.NOFOLLOW_LINKS))
            throw new ServiceException("附件不存在或不属于当前账号",403);
        return marker+name;
    }

    static Path privateRoot() {
        Path profile=Path.of(RuoYiConfig.getProfile()).toAbsolutePath().normalize();
        if(profile.getFileName()==null) throw new ServiceException("平台上传目录不能是磁盘根目录",503);
        // 不位于 /profile/** 匿名静态资源映射之下。
        return profile.resolveSibling(profile.getFileName()+"-medical-private");
    }

    static String validateImage(MultipartFile file) throws IOException {
        if(file==null || file.isEmpty() || file.getSize()>MAX_BYTES) throw new ServiceException("图片不能为空且不得超过8MB",400);
        String extension=FilenameUtils.getExtension(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        try {FileUploadUtils.assertAllowed(file,EXTENSIONS);} catch(Exception ex) {throw new ServiceException("仅支持JPG、PNG、GIF、BMP图片",400);}
        String expected=extension.equals("jpg")||extension.equals("jpeg")?"jpeg":extension;
        try(var input=ImageIO.createImageInputStream(file.getInputStream())) {
            if(input==null) throw new ServiceException("图片内容无效",400);
            var readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext()) throw new ServiceException("图片内容与文件类型不符",400);
            var reader=readers.next();
            try {
                reader.setInput(input,true,true);
                String actual=reader.getFormatName().toLowerCase(Locale.ROOT);
                if(!expected.equals(actual)) throw new ServiceException("图片内容与扩展名不符",400);
                long pixels=(long)reader.getWidth(0)*reader.getHeight(0);
                if(pixels<1 || pixels>20_000_000L) throw new ServiceException("图片尺寸过大或无效",400);
            } finally {reader.dispose();}
        }
        String mime=file.getContentType();
        String actualMime="image/"+expected;
        if(mime!=null && !mime.equalsIgnoreCase(actualMime) && !(expected.equals("jpeg") && mime.equalsIgnoreCase("image/jpg"))
                && !mime.equalsIgnoreCase("application/octet-stream")) throw new ServiceException("图片MIME类型不符",400);
        return extension;
    }
}
