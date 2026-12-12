package com.yupi.yuaiagent.constant;



import java.io.File;

import java.nio.file.Paths;



/**

 * 文件相关常量

 *

 * 定义文件操作相关的常量配置，包括：

 * - 文件保存目录

 * - 临时文件目录

 * - 输出文件目录

 * - 文件大小限制

 * - 允许的文件类型

 *

 * 【目录结构】

 * {project_root}/tmp/          # 文件保存根目录

 *   ├── temp/                  # 临时文件目录（处理中的文件）

 *   └── output/                # 输出文件目录（生成的 PDF 等）

 *

 * 【使用示例】

 * // 获取文件保存目录

 * String saveDir = FileConstant.FILE_SAVE_DIR;

 *

 * // 应用启动时初始化目录

 * FileConstant.ensureDirectoriesExist();

 *

 * 【设计说明】

 * 使用 final class + private 构造器防止实例化和继承，

 * 这是 Java 定义常量类的推荐方式（相比接口更规范）。

 *

 * @author yupi

 */

public final class FileConstant {



    /**

     * 私有构造器，防止实例化

     *

     * 常量类不应被实例化，所有成员都是静态的

     */

    private FileConstant() {

        throw new UnsupportedOperationException("常量类不允许实例化");

    }



    // ==================== 目录配置 ====================



    /**

     * 文件保存根目录

     *

     * 使用 {@link Paths#get} 确保跨平台兼容性，

     * 自动处理不同操作系统的路径分隔符（Windows: \，Linux/Mac: /）。

     *

     * 默认为项目根目录下的 tmp 文件夹，即 {user.dir}/tmp

     *

     * 示例：

     * - Windows: D:\projects\yu-ai-agent\tmp

     * - Linux: /home/user/yu-ai-agent/tmp

     */

    public static final String FILE_SAVE_DIR = Paths.get(

            System.getProperty("user.dir"), "tmp"

    ).toString();



    /**

     * 临时文件目录

     *

     * 用于存放处理中的临时文件，如：

     * - 下载中的文件

     * - 转换中的中间文件

     * - 缓存文件

     *

     * 建议定期清理此目录

     */

    public static final String TEMP_DIR = Paths.get(FILE_SAVE_DIR, "temp").toString();



    /**

     * 输出文件目录

     *

     * 用于存放生成的最终文件，如：

     * - AI 生成的 PDF 报告

     * - 导出的文档

     * - 下载的资源文件

     */

    public static final String OUTPUT_DIR = Paths.get(FILE_SAVE_DIR, "output").toString();



    // ==================== 文件限制 ====================



    /**

     * 单个文件最大大小：10MB

     *

     * 用于限制上传、下载、处理的文件大小，防止：

     * - 内存溢出

     * - 磁盘空间耗尽

     * - 处理超时

     */

    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024L;



    /**

     * 允许处理的文件扩展名

     *

     * 白名单机制，只允许处理以下类型的文件：

     * - 文本文件：txt, md, json, xml

     * - 文档文件：pdf, doc, docx

     *

     * 不在此列表中的文件类型将被拒绝处理

     */

    public static final String[] ALLOWED_EXTENSIONS = {

            "txt", "pdf", "doc", "docx", "md", "json", "xml"

    };



    // ==================== 工具方法 ====================



    /**

     * 确保所有必要的目录存在

     *

     * 在应用启动时调用此方法，确保文件操作所需的目录都已创建。

     * 如果目录不存在，会自动创建（包括父目录）。

     *

     * 建议在 Spring Boot 启动类或 @PostConstruct 方法中调用：

     * @PostConstruct

     * public void init() {

     *     FileConstant.ensureDirectoriesExist();

     * }

     *

     * @return true 如果所有目录都存在或创建成功，false 如果任一目录创建失败

     */

    public static boolean ensureDirectoriesExist() {

        return createDirIfNotExists(FILE_SAVE_DIR)

                && createDirIfNotExists(TEMP_DIR)

                && createDirIfNotExists(OUTPUT_DIR);

    }



    /**

     * 创建目录（如果不存在）

     *

     * 使用 {@link File#mkdirs()} 创建目录，会同时创建所有必要的父目录

     *

     * @param dirPath 目录路径

     * @return true 如果目录已存在或创建成功，false 如果创建失败

     */

    private static boolean createDirIfNotExists(String dirPath) {

        File dir = new File(dirPath);

        if (!dir.exists()) {

            return dir.mkdirs();

        }

        return true;

    }



    /**

     * 检查文件扩展名是否允许

     *

     * 根据 {@link #ALLOWED_EXTENSIONS} 白名单检查文件类型

     *

     * @param filename 文件名（如 "report.pdf"）

     * @return true 如果文件扩展名在允许列表中

     */

    public static boolean isAllowedExtension(String filename) {

        if (filename == null || !filename.contains(".")) {

            return false;

        }

        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();

        for (String allowed : ALLOWED_EXTENSIONS) {

            if (allowed.equalsIgnoreCase(extension)) {

                return true;

            }

        }

        return false;

    }



    /**

     * 检查文件大小是否在限制内

     *

     * @param fileSize 文件大小（字节）

     * @return true 如果文件大小不超过 {@link #MAX_FILE_SIZE}

     */

    public static boolean isFileSizeAllowed(long fileSize) {

        return fileSize > 0 && fileSize <= MAX_FILE_SIZE;

    }

}

