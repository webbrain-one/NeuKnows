package com.neuknows.student.util;

import java.io.InputStream;
import java.util.Iterator;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.MimeType;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AcademicDataParser {

    /**
     * 智能解析"Excel"文件，兼容真正的Excel格式和HTML表格伪装的.xls文件。
     */
    public static String parseExcelToMarkdown(InputStream inputStream) throws Exception {
        try {
            // 首先，尝试作为标准的Excel文件解析
            return parseAsRealExcel(inputStream);
        } catch (Exception e) {
            // 如果作为Excel解析失败，记录一个警告，然后尝试作为HTML解析
            // 注意：需要重置输入流，但InputStream不支持mark/reset，所以调用方需要传入可重复读的流，
            // 或者我们在这里牺牲一点性能，让调用方传递byte[]
            // 为了简化，我们假设调用方会处理。在我们的场景中，VectorizationService可以重新从文件获取流。
            // 实际上，更健壮的方式是先读入byte[]
            log.warn("作为标准Excel解析失败，将回退到HTML解析模式。错误: {}", e.getMessage());
            // 【重要】由于inputStream可能已被消耗，这里我们无法直接复用。
            // 我们需要在调用层处理这个问题。暂时先抛出异常，让调用层来捕获和重试。
            // 这是一个更清晰的设计。
            throw new FallbackToHtmlException(e);
        }
    }

    /**
     * 解析上传的Excel文件（课表、成绩单等）并将其转换为对LLM友好的Markdown格式。
     *
     * @param inputStream Excel文件的输入流
     * @return 转换后的Markdown字符串
     * @throws Exception 如果文件解析失败
     */
    public static String parseAsRealExcel(InputStream inputStream) throws Exception {
        Workbook workbook = WorkbookFactory.create(inputStream);
        StringBuilder markdownBuilder = new StringBuilder();

        // 遍历所有工作表 (Sheet)
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            Sheet sheet = workbook.getSheetAt(i);
            markdownBuilder.append("## ").append(sheet.getSheetName()).append("\n\n");

            // 创建一个数据格式化器，以便将所有单元格内容都处理为字符串
            DataFormatter dataFormatter = new DataFormatter();
            // 遍历所有行
            for (Row row : sheet) {
                Iterator<Cell> cellIterator = row.cellIterator();

                // 构建Markdown表格的一行
                markdownBuilder.append("| ");
                while (cellIterator.hasNext()) {
                    Cell cell = cellIterator.next();
                    String cellValue = dataFormatter.formatCellValue(cell).trim();
                    markdownBuilder.append(cellValue).append(" | ");
                }
                markdownBuilder.append("\n");

                // 如果是第一行（表头），则在下面添加分隔线
                if (row.getRowNum() == 0) {
                    markdownBuilder.append("|");
                    for (int j = 0; j < row.getLastCellNum(); j++) {
                        markdownBuilder.append("---|");
                    }
                    markdownBuilder.append("\n");
                }
            }
            markdownBuilder.append("\n\n");
        }
        return markdownBuilder.toString();
    }

    /**
     * 解析PDF文件。首先用Tika提取纯文本，然后调用LLM进行结构化重构。
     *
     * @param inputStream PDF文件的输入流
     * @param chatClient  用于调用LLM的ChatClient实例
     * @return LLM重构后的Markdown字符串
     * @throws Exception 如果提取或LLM调用失败
     */
    public static String parsePdfToMarkdown(InputStream inputStream, ChatClient chatClient) throws Exception {
        // 1. 将输入流完整读入字节数组
        byte[] pdfData = inputStream.readAllBytes();
        if (pdfData.length == 0) {
            throw new IllegalArgumentException("PDF文件内容为空。");
        }

        // 2. 准备一个适合直接文件处理的Prompt
        String systemPrompt = """
                你是一个专业的数据处理助手。你的任务是分析我上传的这份PDF文件，该文件是**学生的培养方案**或**成绩单**，并将其内容转换成一个结构清晰、对后续问答友好的Markdown格式。

                请遵循以下规则：
                1.  **仔细分析整个PDF文件的内容和结构。**
                2.  **如果是学生的“培养方案”：**
                    -   请识别并整理专业名称、所属院系、总学分要求、学制、课程类别划分（如通识教育、学科基础、专业核心、专业选修、实践环节等）、必修课程列表、选修课程列表、毕业要求、学位授予条件等关键信息。
                    -   在呈现课程列表时，请使用Markdown表格，包含课程名称、学分、开课学期等。
                    -   其他非表格信息（如总学分要求、毕业条件）请使用Markdown标题、列表或普通文本段落组织。
                3.  **如果是学生的“成绩单”：**
                    -   请识别并整理学生姓名、学号、专业、各门课程的名称、学分、成绩、绩点、修读学期等关键信息。
                    -   请务必使用Markdown表格格式来呈现课程成绩列表。
                    -   同时，请汇总并列出总学分、平均绩点（GPA）等总结性数据。
                4.  **如果文件内容无法识别为上述两种特定类型，或者内容明显不相关：**
                    -   请返回一条错误信息，例如：“无法将此文件识别为有效的培养方案或成绩单。”
                5.  **格式要求：**
                    -   忽略所有无关的页眉、页脚、页码、扫描日期和广告信息。
                    -   你的输出必须是纯粹的Markdown格式，不要包含任何额外的解释、对话、开场白或结束语。
                    -   确保所有提取的信息完整、准确，特别是数字、日期和名称。
                """;

        // 3. 将PDF数据包装成 Media 对象
        Media pdfMedia = new Media(MimeType.valueOf("application/pdf"), new ByteArrayResource(pdfData));

        // 4. 调用LLM，同时发送指令文本和PDF文件
        String structuredMarkdown = chatClient.prompt()
                .system(systemPrompt)
                .user(userSpec -> userSpec
                        .text("请分析这份PDF文档，并根据你的指示将其转换为结构化的Markdown。") // 附加的文本指令
                        .media(pdfMedia) // 附上PDF文件
                )
                .call()
                .content();

        log.info("多模态模型成功解析PDF并返回了结构化Markdown。");
        return structuredMarkdown;
    }

    /**
     * 将HTML表格内容解析为Markdown。
     */
    public static String parseHtmlToMarkdown(InputStream inputStream) throws Exception {
        Document doc = Jsoup.parse(inputStream, "UTF-8", "");
        StringBuilder markdownBuilder = new StringBuilder();

        // 查找HTML中的所有<table>标签
        Elements tables = doc.select("table");
        for (Element table : tables) {
            Elements rows = table.select("tr");
            boolean isFirstRow = true;
            for (Element row : rows) {
                // 同时选择 <th> (表头) 和 <td> (数据) 单元格
                Elements cells = row.select("th, td");
                markdownBuilder.append("| ");
                for (Element cell : cells) {
                    markdownBuilder.append(cell.text().trim()).append(" | ");
                }
                markdownBuilder.append("\n");

                // 如果是第一行，则添加Markdown表格的分隔线
                if (isFirstRow) {
                    markdownBuilder.append("|");
                    for (int i = 0; i < cells.size(); i++) {
                        markdownBuilder.append("---|");
                    }
                    markdownBuilder.append("\n");
                    isFirstRow = false;
                }
            }
            markdownBuilder.append("\n\n");
        }
        return markdownBuilder.toString();
    }

    // 自定义一个内部异常，用于清晰地传递回退信号
    public static class FallbackToHtmlException extends Exception {
        public FallbackToHtmlException(Throwable cause) {
            super(cause);
        }
    }
}