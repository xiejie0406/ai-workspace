package com.ruoyi.mixun.chat.utils.oss.util;

import org.apache.logging.log4j.util.Strings;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 媒体类型工具类
 *
 * @author ruoyi
 */
public class MimeTypeUtil {

    public static final String[] IMAGE_EXTENSION = {"bmp", "gif", "jpg", "jpeg", "png"};

    public static final String[] FLASH_EXTENSION = {"swf", "flv"};

    public static final String[] MEDIA_EXTENSION = {"swf", "flv", "mp3", "wav", "wma", "wmv", "mid", "avi", "mpg",
            "asf", "rm", "rmvb"};

    public static final String[] VIDEO_EXTENSION = {"mp4", "avi", "rmvb"};

    public static final String[] CERT_EXTENSION = {"p12"};

    public static final String[] EXCEL_EXTENSION = {"xlsx", "xls"};

    public static final String[] DEFAULT_ALLOWED_EXTENSION = {
            // 图片
            "bmp", "gif", "jpg", "jpeg", "png",
            // word excel powerpoint
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "html", "htm", "txt",
            // 压缩文件
            "rar", "zip", "gz", "bz2",
            // 视频格式
            "mp4", "avi", "rmvb",
            // pdf
            "pdf"};

    private static final Map<String, String> CONTENT_TYPE_MAP = new HashMap<String, String>() {
        {
            put("bmp", "image/bmp");
            put("gif", "image/gif");
            put("jpeg", "image/jpeg");
            put("jpg", "image/jpg");
            put("png", "image/png");
            put("html", "text/html");
            put("txt", "text/plain");
            put("vsd", "application/vnd.visio");
            put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
            put("ppt", "application/vnd.ms-powerpoint");
            put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            put("doc", "application/msword");
            put("xml", "text/xml");
            put("mp4", "video/mp4");
            put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            put("xls", "application/vnd.ms-excel");
            put("p12", "application/x-x509-key; format=der");
            put("default", "default");
        }
    };

    public static String getExtension(String prefix) {
        Set<Map.Entry<String, String>> entries = CONTENT_TYPE_MAP.entrySet();
        for (Map.Entry<String, String> entry : entries) {
            if (entry.getValue().equalsIgnoreCase(prefix)) {
                return entry.getKey();
            }
        }
        return Strings.EMPTY;
    }

    public static String getContentType(String filenameExtension) {
        filenameExtension = filenameExtension.replace(".", "");
        Set<String> keys = CONTENT_TYPE_MAP.keySet();
        for (String key : keys) {
            if (key.equalsIgnoreCase(filenameExtension)) {
                return CONTENT_TYPE_MAP.get(key);
            }
        }
        return CONTENT_TYPE_MAP.get("default");
    }
}
