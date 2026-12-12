package com.yupi.yuaiagent.tools;



import cn.hutool.core.io.FileUtil;

import cn.hutool.http.HttpRequest;

import cn.hutool.http.HttpResponse;

import com.yupi.yuaiagent.constant.FileConstant;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.io.File;

import java.util.Set;



/**

 * 资源下载工具

 *

 * 安全措施: URL协议白名单、内网地址过滤(防SSRF)、超时限制、文件大小限制、文件名校验

 *

 * @author yupi

 * @since 1.0.0

 */

public class ResourceDownloadTool {



    private static final String DOWNLOAD_DIR = FileConstant.FILE_SAVE_DIR + "/download";



    private static final int CONNECT_TIMEOUT = 10_000;



    private static final int READ_TIMEOUT = 60_000;



    /**

     * 最大允许下载的文件大小(100MB)

     * 安全措施: 防止下载超大文件耗尽磁盘空间

     */

    private static final long MAX_FILE_SIZE = 100 * 1024 * 1024;



    /**

     * 禁止访问的内网地址前缀(防SSRF攻击)

     * 安全说明: SSRF(Server-Side Request Forgery)攻击者可能利用下载功能访问内部系统

     */

    private static final Set<String> BLOCKED_HOST_PREFIXES = Set.of(

        "localhost",

        "127.0.0.1",

        "0.0.0.0",

        "10.",

        "172.16.", "172.17.", "172.18.", "172.19.",

        "172.20.", "172.21.", "172.22.", "172.23.",

        "172.24.", "172.25.", "172.26.", "172.27.",

        "172.28.", "172.29.", "172.30.", "172.31.",

        "192.168."

    );



    /**

     * 从URL下载资源文件

     *

     * @param url      资源的URL地址(仅支持HTTP/HTTPS)

     * @param fileName 保存的文件名(不含路径)

     * @return 操作结果信息; 成功返回文件路径,失败返回错误信息

     */

    @Tool(description = "Download a resource from a given URL and save it locally. Only HTTP/HTTPS URLs are allowed.")

    public String downloadResource(

            @ToolParam(description = "URL of the resource to download (HTTP/HTTPS only)") String url,

            @ToolParam(description = "Name of the file to save (without path)") String fileName) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        String urlError = validateUrl(url);

        if (urlError != null) {

            return urlError;

        }



        if (!isValidFileName(fileName)) {

            return "Error: Invalid file name. File name cannot contain path characters like '..' or '/' or '\\'.";

        }



        String filePath = DOWNLOAD_DIR + "/" + fileName;



        try {

            FileUtil.mkdir(DOWNLOAD_DIR);



            HttpResponse response = HttpRequest.get(url)

                .setConnectionTimeout(CONNECT_TIMEOUT)

                .setReadTimeout(READ_TIMEOUT)

                .executeAsync();



            if (!response.isOk()) {

                return "Error: HTTP request failed with status " + response.getStatus();

            }



            String contentLength = response.header("Content-Length");

            if (contentLength != null) {

                try {

                    long size = Long.parseLong(contentLength);

                    if (size > MAX_FILE_SIZE) {

                        return "Error: File too large. Maximum allowed size is 100MB, but file is "

                               + (size / 1024 / 1024) + "MB.";

                    }

                } catch (NumberFormatException e) {

                    // Content-Length 格式错误,忽略大小检查

                }

            }



            response.writeBody(new File(filePath));



            return "Resource downloaded successfully: " + filePath;

        } catch (Exception e) {

            return "Error downloading resource: " + e.getMessage();

        }

    }



    /**

     * 验证URL安全性

     * 安全说明: 防止SSRF攻击和非法协议访问

     *

     * @param url 待验证的URL

     * @return null表示验证通过; 否则返回错误信息

     */

    private String validateUrl(String url) {

        if (url == null || url.isBlank()) {

            return "Error: URL cannot be empty.";

        }



        String lowerUrl = url.toLowerCase();



        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {

            return "Error: Only HTTP and HTTPS URLs are allowed.";

        }



        for (String blockedPrefix : BLOCKED_HOST_PREFIXES) {

            if (lowerUrl.contains("://" + blockedPrefix) ||

                lowerUrl.contains("://" + blockedPrefix + ":") ||

                lowerUrl.contains("://" + blockedPrefix + "/")) {

                return "Error: Access to internal network addresses is not allowed for security reasons.";

            }

        }



        return null;

    }



    /**

     * 验证文件名是否合法

     * 安全说明: 防止路径遍历攻击

     *

     * @param fileName 待验证的文件名

     * @return true-文件名合法; false-文件名非法

     */

    private boolean isValidFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {

            return false;

        }

        return !fileName.contains("..")

            && !fileName.contains("/")

            && !fileName.contains("\\");

    }

}

