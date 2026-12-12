package com.yupi.yuaiagent.tools;



import cn.hutool.core.io.FileUtil;

import com.itextpdf.kernel.font.PdfFont;

import com.itextpdf.kernel.font.PdfFontFactory;

import com.itextpdf.kernel.pdf.PdfDocument;

import com.itextpdf.kernel.pdf.PdfWriter;

import com.itextpdf.layout.Document;

import com.itextpdf.layout.element.Paragraph;

import com.yupi.yuaiagent.constant.FileConstant;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.io.IOException;



/**

 * PDF生成工具，支持中文内容和多段落文本

 *

 * @author yupi

 */

public class PDFGenerationTool {



    /**

     * PDF文件存储目录

     */

    private static final String PDF_DIR = FileConstant.FILE_SAVE_DIR + "/pdf";



    /**

     * 中文字体名称（iText内置STSongStd-Light）

     */

    private static final String CHINESE_FONT_NAME = "STSongStd-Light";



    /**

     * 字体编码（UniGB-UCS2-H支持简体中文）

     */

    private static final String FONT_ENCODING = "UniGB-UCS2-H";



    /**

     * 缓存的中文字体对象，采用双重检查锁定模式实现懒加载

     */

    private volatile PdfFont cachedFont;



    /**

     * 生成PDF文件

     *

     * @param fileName 保存的文件名（建议以.pdf结尾，否则自动添加）

     * @param content  PDF内容文本，支持换行符分段

     * @return 操作结果，成功返回文件路径，失败返回错误信息

     */

    @Tool(description = "Generate a PDF file with given content. Supports Chinese text and multi-paragraph content.")

    public String generatePDF(

            @ToolParam(description = "Name of the PDF file (e.g., 'report.pdf')") String fileName,

            @ToolParam(description = "Text content to be included in the PDF. Use \\n for new paragraphs.") String content) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        // 防止路径遍历攻击

        if (!isValidFileName(fileName)) {

            return "Error: Invalid file name. File name cannot contain path characters like '..' or '/' or '\\'.";

        }



        // 确保文件名以.pdf结尾

        if (!fileName.toLowerCase().endsWith(".pdf")) {

            fileName = fileName + ".pdf";

        }



        String filePath = PDF_DIR + "/" + fileName;



        try {

            // 确保目录存在

            FileUtil.mkdir(PDF_DIR);



            // 创建PDF文档（使用try-with-resources自动关闭资源）

            try (PdfWriter writer = new PdfWriter(filePath);

                 PdfDocument pdf = new PdfDocument(writer);

                 Document document = new Document(pdf)) {



                // 获取或创建中文字体（懒加载 + 缓存）

                PdfFont font = getChineseFont();

                document.setFont(font);



                // 按换行符分割内容，支持多段落

                String[] lines = content.split("\n");

                for (String line : lines) {

                    Paragraph paragraph = new Paragraph(line);

                    document.add(paragraph);

                }

            }



            return "PDF generated successfully: " + filePath;

        } catch (IOException e) {

            // TODO: 生产环境应使用日志框架记录详细错误

            return "Error generating PDF: " + e.getMessage();

        }

    }



    /**

     * 获取中文字体（双重检查锁定懒加载）

     *

     * @return 中文字体对象

     * @throws IOException 字体创建失败时抛出

     */

    private PdfFont getChineseFont() throws IOException {

        if (cachedFont == null) {

            synchronized (this) {

                if (cachedFont == null) {

                    cachedFont = PdfFontFactory.createFont(

                        CHINESE_FONT_NAME,

                        FONT_ENCODING

                    );

                }

            }

        }

        return cachedFont;

    }



    /**

     * 验证文件名是否合法，防止路径遍历攻击

     *

     * @param fileName 待验证的文件名

     * @return true-文件名合法，false-文件名非法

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

