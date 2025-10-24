package com.neuknows.core.service;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.neuknows.common.config.AsyncConfig;
import com.neuknows.common.entity.PersonalDocument;
import com.neuknows.common.entity.PublicDocument;
import com.neuknows.common.entity.enums.DocumentCategory;
import com.neuknows.common.entity.enums.ProcessingStatus;
import com.neuknows.common.exception.AsyncProcessingException;
import com.neuknows.common.repository.PersonalDocumentRepository;
import com.neuknows.common.repository.PublicDocumentRepository;
import com.neuknows.student.util.AcademicDataParser;
import com.neuknows.student.util.AcademicDataParser.FallbackToHtmlException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class VectorizationService {

    private final VectorStore vectorStore;
    private final PublicDocumentRepository publicDocumentRepository;
    private final PersonalDocumentRepository personalDocumentRepository;
    private final ChatClient chatClient;

    /**
     * 这是一个在独立事务中运行的异步方法，负责文档的向量化处理。
     * 该方法会根据传入的文档实体类型（公共或个人文档）更新其处理状态。
     *
     * @param documentEntity PublicDocument 或 PersonalDocument 实体
     * @param metadata       包含文档ID、类型（public/personal）等关键信息的元数据
     */
    @Async(AsyncConfig.VECTOR_TASK_EXECUTOR)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processAndStoreAsync(Object documentEntity, Map<String, Object> metadata) {
        Long docId;
        Path filePath;

        // 判断文档类型并获取ID和路径
        if (documentEntity instanceof PublicDocument doc) {
            docId = doc.getId();
            filePath = Paths.get(doc.getFilePath());
        } else if (documentEntity instanceof PersonalDocument doc) {
            docId = doc.getId();
            filePath = Paths.get(doc.getFilePath());
        } else {
            log.error("不支持的文档实体类型: {}", documentEntity.getClass().getName());
            return;
        }

        try {
            updateStatus(documentEntity, ProcessingStatus.PROCESSING, null);
            processAndStore(filePath, metadata); // 调用核心处理逻辑
            updateStatus(documentEntity, ProcessingStatus.COMPLETED, null);
        } catch (AsyncProcessingException e) {
            // 【第一层捕获】专门捕获我们预期的处理异常
            log.warn("文档处理业务失败 (ID: {}, Type: {}): {}", docId, metadata.get("document_type"), e.getMessage());
            updateStatus(documentEntity, ProcessingStatus.FAILED, "业务处理失败: " + e.getMessage());

        } catch (Exception e) {
            // 【第二层捕获】捕获所有其他意外的系统异常
            log.error("异步处理文档时发生未知内部错误 (ID: {}, Type: {}):", docId, metadata.get("document_type"), e);
            updateStatus(documentEntity, ProcessingStatus.FAILED, "发生未知内部错误，请联系管理员。");
        }
    }

    /**
     * 对指定的文档文件进行解析、分块、向量化并存入向量数据库。
     * 这是整个文档处理流程的核心。该方法现在是私有的，由异步方法调用。
     *
     * @param filePath 文档文件的路径
     * @param metadata 包含文档ID、类型（public/personal）等关键信息的元数据
     */
    private void processAndStore(Path filePath, Map<String, Object> metadata) {
        try {
            log.info("开始解析文档: {}", filePath);
            String textContent;

            DocumentCategory category = DocumentCategory
                    .valueOf(metadata.getOrDefault("category", "GENERAL").toString());
            String fileName = metadata.get("file_name").toString();
            String fileExtension = StringUtils.getFilenameExtension(fileName);

            if (category == DocumentCategory.ACADEMIC_RECORDS) {
                log.info("检测到教务文档，文件类型为: {}", fileExtension);

                if ("xls".equalsIgnoreCase(fileExtension) || "xlsx".equalsIgnoreCase(fileExtension)) {
                    try (InputStream inputStream = Files.newInputStream(filePath)) {
                        // 尝试用Excel解析器
                        textContent = AcademicDataParser.parseExcelToMarkdown(inputStream);
                    } catch (FallbackToHtmlException e) {
                        // 如果捕获到回退信号，则用HTML解析器重试
                        log.warn("Excel解析失败，回退到HTML解析模式: {}", filePath);
                        try (InputStream inputStream = Files.newInputStream(filePath)) {
                            textContent = AcademicDataParser.parseHtmlToMarkdown(inputStream);
                        }
                    }
                } else if ("pdf".equalsIgnoreCase(fileExtension)) {
                    // PDF逻辑不变
                    try (InputStream inputStream = Files.newInputStream(filePath)) {
                        textContent = AcademicDataParser.parsePdfToMarkdown(inputStream, chatClient);
                    }
                } else {
                    throw new AsyncProcessingException("不支持的教务文件类型: " + fileExtension);
                }
            } else {
                log.info("使用通用 Tika 解析器。");
                textContent = parseDocumentWithTika(filePath);
            }

            if (textContent.isBlank()) {
                throw new AsyncProcessingException("文档内容为空或无法解析。");
            }

            Document document = new Document(textContent, metadata);

            log.info("开始分割文档: {}", metadata.get("file_name"));
            TokenTextSplitter textSplitter = new TokenTextSplitter(
                    512, // 1. chunkSize: 我们期望的每个块的最大Token数，512是一个很好的起点。
                    200, // 2. minChunkSizeChars: 块的最小字符数，防止产生过小的、无意义的碎片块。
                    0, // 3. minChunkLengthToEmbed: 小于此长度的块可能会被丢弃或合并，设为0表示不丢弃。
                    10000, // 4. maxNumChunks: 对单个文档允许生成的最大块数，这是一个安全限制，防止超大文档撑爆内存。
                    true // 5. keepSeparator: 是否在块的末尾保留句子分隔符，通常设为true以保持语义完整。
            );
            List<Document> chunks = textSplitter.apply(List.of(document));
            log.info("文档被分割成 {} 个块。", chunks.size());

            log.info("开始将文档块存入向量数据库...");
            vectorStore.add(chunks);
            log.info("文档 {} 已成功向量化并存储。", metadata.get("file_name"));

        } catch (Exception e) {
            log.error("处理文档失败，路径: {}, 元数据: {}", filePath, metadata, e);
            throw new AsyncProcessingException("文档处理失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从向量数据库中删除与指定元数据过滤器匹配的所有数据。
     * 支持根据 `document_id` 和 `document_type` 进行精确删除。
     *
     * @param metadataFilter 包含用于过滤的元数据键值对 (例如: {"document_id": "123",
     *                       "document_type": "personal"})
     */
    public void deleteFromVectorStore(Map<String, Object> metadataFilter) {
        log.info("准备从向量数据库中删除与元数据过滤器匹配的所有分块: {}", metadataFilter);

        // 使用元数据构造过滤表达式
        String filterExpression = metadataFilter.entrySet().stream()
                .map(entry -> entry.getKey() + " == '" + entry.getValue().toString() + "'")
                .collect(Collectors.joining(" && "));

        log.info("生成的过滤表达式: {}", filterExpression);

        SearchRequest request = SearchRequest.builder()
                .query(UUID.randomUUID().toString()) // 随机查询，主要靠filter
                .filterExpression(filterExpression)
                .topK(1000) // 确保能找到足够多的块来删除
                .build();
        try {
            List<Document> documentsToDelete = vectorStore.similaritySearch(request);
            if (documentsToDelete == null || documentsToDelete.isEmpty()) {
                log.warn("在向量数据库中未找到与过滤器 {} 匹配的分块。", filterExpression);
                return;
            }
            List<String> chunkIds = documentsToDelete.stream().map(Document::getId).collect(Collectors.toList());
            log.info("找到 {} 个相关分块，准备删除。", chunkIds.size());
            vectorStore.delete(chunkIds);
            log.info("成功删除与过滤器 {} 匹配的所有分块。", filterExpression);
        } catch (UnsupportedOperationException e) {
            log.error("当前配置的 VectorStore 不支持元数据过滤搜索或删除操作。", e);
        } catch (Exception e) {
            log.error("从向量库删除文档时发生错误, 过滤器: {}", filterExpression, e);
        }
    }

    /**
     * 这是一个独立的、拥有自己事务的方法，专门用于更新文档的处理状态和错误信息。
     * 支持更新 PublicDocument 和 PersonalDocument 两种类型的文档状态。
     * 这样做可以避免在异步方法中因业务逻辑异常而导致的状态更新回滚问题。
     *
     * @param documentEntity 待更新的文档实体（PublicDocument 或 PersonalDocument）
     * @param status         新的处理状态
     * @param errorMessage   错误信息（如果状态为 FAILED）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatus(Object documentEntity, ProcessingStatus status, String errorMessage) {
        if (documentEntity instanceof PublicDocument doc) {
            publicDocumentRepository.findById(doc.getId()).ifPresent(d -> {
                d.setProcessingStatus(status);
                d.setErrorMessage(errorMessage);
                publicDocumentRepository.save(d);
            });
        } else if (documentEntity instanceof PersonalDocument doc) {
            personalDocumentRepository.findById(doc.getId()).ifPresent(d -> {
                d.setProcessingStatus(status);
                d.setErrorMessage(errorMessage);
                personalDocumentRepository.save(d);
            });
        }
    }

    /**
     * 使用 Apache Tika 从各种格式的文档文件中提取纯文本内容。
     *
     * @param filePath 文档文件的路径
     * @return 提取出的纯文本字符串
     * @throws Exception 如果文件解析失败
     */
    private String parseDocumentWithTika(Path filePath) throws Exception {
        AutoDetectParser parser = new AutoDetectParser();
        BodyContentHandler handler = new BodyContentHandler(-1); // -1 表示不限制输出大小
        Metadata metadata = new Metadata();
        ParseContext context = new ParseContext();
        try (InputStream stream = Files.newInputStream(filePath)) {
            parser.parse(stream, handler, metadata, context);
            return handler.toString();
        }
    }
}