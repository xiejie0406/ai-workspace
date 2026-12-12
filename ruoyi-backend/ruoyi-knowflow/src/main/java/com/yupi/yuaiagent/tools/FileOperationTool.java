package com.yupi.yuaiagent.tools;



import cn.hutool.core.io.FileUtil;

import com.yupi.yuaiagent.constant.FileConstant;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



/**

 * 文件操作工具类

 *

 * 安全措施：

 * - 路径遍历防护：禁止文件名包含 ".." "/" "\" 等字符

 * - 文件大小限制：防止读取超大文件导致OOM

 * - 目录隔离：所有操作限制在 FILE_DIR 目录内

 *

 * @author yupi

 * @since 1.0.0

 */

public class FileOperationTool {



    /**

     * 文件存储根目录，所有文件操作都限制在此目录下，防止路径遍历攻击

     */

    private static final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/file";



    /**

     * 最大允许读取的文件大小（10MB），防止读取超大文件导致内存溢出

     */

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;



    /**

     * 读取指定文件的内容

     *

     * @param fileName 要读取的文件名（不含路径，如 "config.txt"）

     * @return 文件内容字符串；读取失败时返回以 "Error:" 开头的错误信息

     */

    @Tool(description = "Read content from a file in the workspace. Returns file content or error message.")

    public String readFile(

            @ToolParam(description = "Name of a file to read (without path, e.g., 'config.txt')") String fileName) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        // 防止路径遍历攻击

        if (!isValidFileName(fileName)) {

            return "Error: Invalid file name. File name cannot contain path characters like '..' or '/' or '\\'.";

        }



        String filePath = FILE_DIR + "/" + fileName;



        try {

            if (!FileUtil.exist(filePath)) {

                return "Error: File not found: " + fileName;

            }



            // 检查文件大小，防止OOM

            long fileSize = FileUtil.size(FileUtil.file(filePath));

            if (fileSize > MAX_FILE_SIZE) {

                return "Error: File too large. Maximum allowed size is 10MB, but file is "

                       + (fileSize / 1024 / 1024) + "MB.";

            }



            return FileUtil.readUtf8String(filePath);

        } catch (Exception e) {

            return "Error reading file: " + e.getMessage();

        }

    }



    /**

     * 将内容写入指定文件

     *

     * @param fileName 要写入的文件名（不含路径，如 "output.txt"）

     * @param content  要写入的文本内容

     * @return 操作结果信息；成功返回文件路径，失败返回错误信息

     */

    @Tool(description = "Write content to a file in the workspace. Creates file if not exists, overwrites if exists.")

    public String writeFile(

            @ToolParam(description = "Name of the file to write (without path, e.g., 'output.txt')") String fileName,

            @ToolParam(description = "Content to write to the file") String content) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        // 防止路径遍历攻击

        if (!isValidFileName(fileName)) {

            return "Error: Invalid file name. File name cannot contain path characters like '..' or '/' or '\\'.";

        }



        String filePath = FILE_DIR + "/" + fileName;



        try {

            FileUtil.mkdir(FILE_DIR);



            FileUtil.writeUtf8String(content, filePath);



            return "File written successfully to: " + filePath;

        } catch (Exception e) {

            return "Error writing to file: " + e.getMessage();

        }

    }



    /**

     * 验证文件名是否合法，防止路径遍历攻击

     *

     * @param fileName 待验证的文件名

     * @return true-文件名合法；false-文件名非法

     */

    private boolean isValidFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {

            return false;

        }



        // 禁止包含路径遍历字符

        return !fileName.contains("..")

            && !fileName.contains("/")

            && !fileName.contains("\\");

    }

}

