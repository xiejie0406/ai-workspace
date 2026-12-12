package com.ruoyi.mixun.chat.utils.oss.util;

import com.ruoyi.mixun.chat.utils.string.StringUtils;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

/**
 * 文件上传工具类
 *
 * @author ruoyi
 */
public class FileUploadUtil {
    /**
     * 默认大小 100M
     */
    public static final long DEFAULT_MAX_SIZE = -1;

    /**
     * 默认的文件名最大长度 100
     */
    public static final int DEFAULT_FILE_NAME_LENGTH = 100;

    /**
     * 默认上传的地址
     */
    private static String defaultBaseDir = "";

    /**
     * Sets default base dir.
     *
     * @param defaultBaseDir the default base dir
     */
    public static void setDefaultBaseDir(String defaultBaseDir) {
        FileUploadUtil.defaultBaseDir = defaultBaseDir;
    }

    /**
     * Gets default base dir.
     *
     * @return the default base dir
     */
    public static String getDefaultBaseDir() {
        return defaultBaseDir;
    }


    private static File getAbsoluteFile(String uploadDir, String fileName) throws IOException {
        File desc = new File(uploadDir + File.separator + fileName);

        if (!desc.exists()) {
            if (!desc.getParentFile().exists()) {
                desc.getParentFile().mkdirs();
            }
        }
        return desc;
    }

    private static String getPathFileName(String uploadDir, String fileName) throws IOException {
        int dirLastIndex = "".length() + 1;
        String currentDir = StringUtils.substring(uploadDir, dirLastIndex);
        return "/profile/" + currentDir + "/" + fileName;
    }


    /**
     * 判断MIME类型是否是允许的MIME类型
     *
     * @param extension        the extension
     * @param allowedExtension the allowed extension
     * @return boolean
     */
    public static boolean isAllowedExtension(String extension, String[] allowedExtension) {
        for (String str : allowedExtension) {
            if (str.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取文件名的后缀
     *
     * @param file 表单文件
     * @return 后缀名 extension
     */
    public static String getExtension(MultipartFile file) {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (StringUtils.isEmpty(extension)) {
            extension = MimeTypeUtil.getExtension(file.getContentType());
        }
        return extension;
    }


}
