package com.ruoyi.mixun.common.utils.oss.util;

import cn.hutool.core.lang.UUID;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.lang.Nullable;
import org.springframework.util.StreamUtils;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

/**
 * 文件处理工具类
 *
 * @author ruoyi
 */
@Slf4j
public class FileUtil {
    /**
     * The constant FILENAME_PATTERN.
     */
    public static String FILENAME_PATTERN = "[a-zA-Z0-9_\\-\\|\\.\\u4e00-\\u9fa5]+";

    /**
     * 输出指定文件的byte数组
     *
     * @param filePath 文件路径
     * @param os       输出流
     * @return
     * @throws IOException the io exception
     */
    public static void writeBytes(String filePath, OutputStream os) throws IOException {
        FileInputStream fis = null;
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                throw new FileNotFoundException(filePath);
            }
            fis = new FileInputStream(file);
            byte[] b = new byte[1024];
            int length;
            while ((length = fis.read(b)) > 0) {
                os.write(b, 0, length);
            }
        } finally {
            try {
                os.close();
            } catch (IOException e1) {
                e1.printStackTrace();
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e1) {
                    e1.printStackTrace();
                }
            }
        }
    }

    /**
     * 删除文件
     *
     * @param filePath 文件
     * @return boolean boolean
     */
    public static boolean deleteFile(String filePath) {
        boolean flag = false;
        File file = new File(filePath);
        // 路径为文件且不为空则进行删除
        if (file.isFile() && file.exists()) {
            flag = file.delete();
        }
        return flag;
    }

    /**
     * 文件名称验证
     *
     * @param filename 文件名称
     * @return true 正常 false 非法
     */
    public static boolean isValidFilename(String filename) {
        return filename.matches(FILENAME_PATTERN);
    }

    /**
     * 检查文件是否可下载
     *
     * @param resource 需要下载的文件
     * @return true 正常 false 非法
     */
    public static boolean checkAllowDownload(String resource) {
        // 禁止目录上跳级别
        if (StringUtils.contains(resource, "..")) {
            return false;
        }

        // 检查允许下载的文件规则
        return ArrayUtils.contains(MimeTypeUtil.DEFAULT_ALLOWED_EXTENSION, FileTypeUtil.getFileType(resource));
        // 不在允许下载的文件规则
    }

    /**
     * 下载文件名重新编码
     *
     * @param request  请求对象
     * @param fileName 文件名
     * @return 编码后的文件名 file download header
     * @throws UnsupportedEncodingException the unsupported encoding exception
     */
    public static String setFileDownloadHeader(HttpServletRequest request, String fileName) throws UnsupportedEncodingException {
        final String agent = request.getHeader("USER-AGENT");
        String filename = fileName;
        if (agent.contains("MSIE")) {
            // IE浏览器
            filename = URLEncoder.encode(filename, StandardCharsets.UTF_8);
            filename = filename.replace("+", " ");
        } else if (agent.contains("Firefox")) {
            // 火狐浏览器
            filename = new String(fileName.getBytes(), "ISO8859-1");
        } else if (agent.contains("Chrome")) {
            // google浏览器
            filename = URLEncoder.encode(filename, StandardCharsets.UTF_8);
        } else {
            // 其它浏览器
            filename = URLEncoder.encode(filename, StandardCharsets.UTF_8);
        }
        return filename;
    }

    /**
     * 下载文件名重新编码
     *
     * @param response     响应对象
     * @param realFileName 真实文件名
     * @return
     * @throws UnsupportedEncodingException the unsupported encoding exception
     */
    public static void setAttachmentResponseHeader(HttpServletResponse response, String realFileName) throws UnsupportedEncodingException {
        String percentEncodedFileName = percentEncode(realFileName);

        String contentDispositionValue = "attachment; filename=" +
                percentEncodedFileName +
                ";" +
                "filename*=" +
                "utf-8''" +
                percentEncodedFileName;

        response.setHeader("Content-disposition", contentDispositionValue);
    }

    /**
     * 百分号编码工具方法
     *
     * @param s 需要百分号编码的字符串
     * @return 百分号编码后的字符串 string
     * @throws UnsupportedEncodingException the unsupported encoding exception
     */
    public static String percentEncode(String s) throws UnsupportedEncodingException {
        String encode = URLEncoder.encode(s, StandardCharsets.UTF_8);
        return encode.replaceAll("\\+", "%20");
    }


    private static final char[] HEX_DIGITS = {'0', '1', '2', '3', '4', '5',
            '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    /**
     * Md 5 string.
     *
     * @param file the file
     * @return the string
     */
    @Nullable
    public static String md5(File file) {
        FileInputStream fileInputStream = null;
        try {
            fileInputStream = new FileInputStream(file);
            byte[] buffer = new byte[1024];
            MessageDigest complete = MessageDigest.getInstance("MD5");
            int numRead = -1;
            while ((numRead = fileInputStream.read(buffer)) != -1) {
                complete.update(buffer, 0, numRead);
            }
            return getFormattedText(complete.digest());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            try {
                if (fileInputStream != null) {
                    fileInputStream.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    /**
     * 对byte数组md5加密
     */
    private static String getFormattedText(byte[] bytes) {
        int len = bytes.length;
        StringBuilder buf = new StringBuilder(len * 2);
        for (byte aByte : bytes) {
            buf.append(HEX_DIGITS[(aByte >> 4) & 0x0f]);
            buf.append(HEX_DIGITS[aByte & 0x0f]);
        }
        return buf.toString();
    }


    /**
     * 通过网络url下载资源对md5加密
     *
     * @param destUrl the dest url
     * @return file md 5 by net url
     */
    @Nullable
    public static String getFileMd5ByNetUrl(String destUrl) {
        HttpURLConnection httpUrl = null;
        InputStream inputStream = null;
        try {
            URL url = new URL(destUrl);
            httpUrl = (HttpURLConnection) url.openConnection();
            httpUrl.setConnectTimeout(30000);
            httpUrl.setReadTimeout(30000);
            httpUrl.connect();
            inputStream = httpUrl.getInputStream();
            if (inputStream != null) {
                MessageDigest complete = MessageDigest.getInstance("MD5");
                int numRead = -1;
                byte[] buffer = new byte[1024];
                while ((numRead = inputStream.read(buffer)) != -1) {
                    complete.update(buffer, 0, numRead);
                }
//                log.info("网络链接：{}，开始md5加密", destUrl);
                //                log.info("网络链接：{}，md5加密得到{}", destUrl, formattedText);
                return getFormattedText(complete.digest());
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("通过网络url下载资源对md5加密，异常");
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (httpUrl != null) {
                try {
                    httpUrl.disconnect();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        return null;
    }


    /**
     * 通过网络url获取byte数组
     *
     * @param destUrl the dest url
     * @return byte [ ]
     */
    @Nullable
    public static byte[] getByteByNetUrl(String destUrl) {
        byte[] data = null;
        try {
            data = StreamUtils.copyToByteArray(getInputStreamByNetUrl(destUrl));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
        }
        return data;
    }


    /**
     * 通过网络url获取InputStream
     *
     * @param destUrl the dest url
     * @return input stream by net url
     */
    @Nullable
    public static InputStream getInputStreamByNetUrl(String destUrl) {
        log.info("网络链接：{}", destUrl);
        HttpURLConnection httpUrl = null;
        try {
            URL url = new URL(destUrl);
            httpUrl = (HttpURLConnection) url.openConnection();
            httpUrl.setConnectTimeout(30000);
            httpUrl.setReadTimeout(30000);
            httpUrl.connect();
            return httpUrl.getInputStream();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                if (Objects.nonNull(httpUrl)) {
                    httpUrl.disconnect();
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 将MultipartFile转为File
     *
     * @param mulFile the mul file
     * @return file file
     * @throws IOException the io exception
     */
    public static File multipartFileToFile(MultipartFile mulFile) throws IOException {
        InputStream ins = mulFile.getInputStream();
        String fileName = mulFile.getOriginalFilename();
        String prefix = getFileNameNoEx(fileName) + UUID.fastUUID();
        String suffix = "." + getExtensionName(fileName);
        File toFile = File.createTempFile(prefix, suffix);
        OutputStream os = new FileOutputStream(toFile);
        int bytesRead = 0;
        byte[] buffer = new byte[8192];
        while ((bytesRead = ins.read(buffer, 0, 8192)) != -1) {
            os.write(buffer, 0, bytesRead);
        }
        os.close();
        ins.close();
        return toFile;
    }

    /**
     * 获取文件扩展名
     *
     * @param filename the filename
     * @return the extension name
     */
    @Nullable
    public static String getExtensionName(@Nullable String filename) {
        if ((filename != null) && (filename.length() > 0)) {
            int dot = filename.lastIndexOf('.');
            if ((dot > -1) && (dot < (filename.length() - 1))) {
                return filename.substring(dot + 1);
            }
        }
        return filename;
    }

    /**
     * 获取不带扩展名的文件名
     *
     * @param filename the filename
     * @return the file name no ex
     */
    @Nullable
    public static String getFileNameNoEx(@Nullable String filename) {
        if ((filename != null) && (filename.length() > 0)) {
            int dot = filename.lastIndexOf('.');
            if ((dot > -1) && (dot < (filename.length()))) {
                return filename.substring(0, dot);
            }
        }
        return filename;
    }

    //
//    /**
//     * Multipart file to file 4 f fmpeg file.
//     *
//     * @param mulFile the mul file
//     * @return the file
//     * @throws Exception the exception
//     */
//    public static File multipartFileToFile4FFmpeg(MultipartFile mulFile) throws Exception {
//        String temPath = null;
//        File toFile = null;
//        try {
//            InputStream ins = mulFile.getInputStream();
//            String fileName = mulFile.getOriginalFilename();
//            String prefix = getFileNameNoEx(fileName) + UUID.fastUUID();
//            String suffix = "." + getExtensionName(fileName);
//            toFile = File.createTempFile(prefix, suffix);
//            OutputStream os = new FileOutputStream(toFile);
//            int bytesRead = 0;
//            byte[] buffer = new byte[8192];
//            while ((bytesRead = ins.read(buffer, 0, 8192)) != -1) {
//                os.write(buffer, 0, bytesRead);
//            }
//            os.close();
//            ins.close();
//            String absolutePath = toFile.getAbsolutePath();
//            temPath = "/tmp";
//            temPath = temPath + "/" + prefix + suffix;
//            VideoConvertUtil.convert(toFile, temPath);
//            log.info("absolutePath={}", absolutePath);
//            toFile.delete();
//        } catch (Exception e) {
//            throw new RuntimeException(e);
//        } finally {
//            if (Objects.nonNull(toFile)) {
//                toFile.delete();
//            }
//        }
//        return new File(temPath);
//    }

}
