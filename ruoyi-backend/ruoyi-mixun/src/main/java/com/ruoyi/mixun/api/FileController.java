package com.ruoyi.mixun.api;


import cn.hutool.core.date.DateUtil;
import com.google.common.collect.Maps;
import com.ruoyi.mixun.common.constant.DateTimeConstant;
import com.ruoyi.mixun.common.compatmodel.R;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.common.utils.oss.util.FileUtil;
import com.ruoyi.mixun.common.utils.oss.util.OssUtil;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.text.MessageFormat;
import java.util.Date;
import java.util.HashMap;

/**
 * 通用请求处理
 *
 * @author meiguang
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.FileController")
@Api(tags = "通用文件管理")
@RequestMapping("/mixun/api/common")
public class FileController {

    @Autowired
    private com.ruoyi.framework.config.ServerConfig serverConfig;

    /**
     * 通用下载请求
     *
     * @param fileName 文件名称
     * @param delete   是否删除
     */
    /*@Operation(summary = "通用文件下载请求")
    @GetMapping("/download")
    public void fileDownload(String fileName, Boolean delete, HttpServletResponse response, HttpServletRequest request) {
        try {
            if (!FileUtil.checkAllowDownload(fileName)) {
                throw new Exception(MessageFormat.format("文件名称({0})非法，不允许下载。 ", fileName));
            }
            String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);

            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtil.setAttachmentResponseHeader(response, realFileName);
            FileUtil.writeBytes(fileName, response.getOutputStream());
            if (delete) {
                FileUtil.deleteFile(fileName);
            }
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }*/

    /**
     * 通用上传请求
     */
    @Operation(summary = "通用文件上传请求")
    @PostMapping("/upload")
    public R<HashMap<String, String>> uploadFile(MultipartFile file, org.springframework.security.core.Authentication authentication) {
        Long uid = authenticatedMember(authentication);
        if (uid == null) return R.fail(401, "请先登录密询会员账号");
        if (file == null || file.isEmpty()) return R.fail("请选择非空图片");
        if (file.getSize() > 10 * 1024 * 1024L) return R.fail("图片不能超过10MB");
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank() || original.length() > 100
                || original.contains("/") || original.contains("\\")
                || original.chars().anyMatch(Character::isISOControl)) return R.fail("图片文件名不合法");
        String profile = com.ruoyi.common.config.RuoYiConfig.getProfile();
        if (profile == null || profile.isBlank()) return R.fail("本地文件目录未配置");
        try {
            // 只使用现有若依profile内的会员子目录，不改平台全局目录或资源授权。
            java.nio.file.Path base = java.nio.file.Path.of(com.ruoyi.common.config.RuoYiConfig.getUploadPath(), "mixun", uid.toString());
            String resourcePath = com.ruoyi.common.utils.file.FileUploadUtils.upload(base.toString().replace('\\', '/'), file,
                    com.ruoyi.common.utils.file.MimeTypeUtils.IMAGE_EXTENSION, true);
            String url = serverConfig.getUrl() + resourcePath;
            HashMap<String, String> map = Maps.newHashMap();
            // 原头像消费者保存fileName为avatarUrl，避免再拼接未配置的OSS域名。
            map.put("fileName", url);
            map.put("url", url);
            map.put("resourcePath", resourcePath);
            return R.ok(map);
        } catch (Exception e) {
            log.warn("本地图片保存失败：{}", e.getClass().getSimpleName());
            return R.fail("图片保存失败，请检查图片格式或稍后重试");
        }
    }

    private Long authenticatedMember(org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream().noneMatch(a -> "MIXUN_MEMBER".equals(a.getAuthority()))) return null;
        String principal = authentication.getName();
        if (principal == null || !principal.startsWith("mixun:")) return null;
        try {
            long uid = Long.parseLong(principal.substring("mixun:".length()));
            return uid > 0 ? uid : null;
        } catch (NumberFormatException e) { return null; }
    }

    /**
     * 本地资源通用下载
     */
    /*@Operation(summary = "本地资源通用下载")
    @GetMapping("/download/resource")
    public void resourceDownload(String resource, HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        try {
            if (!FileUtil.checkAllowDownload(resource)) {
                throw new Exception(MessageFormat.format("资源文件({0})非法，不允许下载。 ", resource));
            }
            // 本地资源路径
            String localPath = baseConfigUtil.getProfilesActive();
            // 数据库资源地址
            String downloadPath = localPath + StringUtils.substringAfter(resource, CommonConstant.RESOURCE_PREFIX);
            // 下载名称
            String downloadName = StringUtils.substringAfterLast(downloadPath, "/");
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtil.setAttachmentResponseHeader(response, downloadName);
            FileUtil.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }*/
}
