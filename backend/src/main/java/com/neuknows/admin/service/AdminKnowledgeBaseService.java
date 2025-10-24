package com.neuknows.admin.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable; 
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.admin.dto.DocumentMetadataDTO;
import com.neuknows.common.entity.PublicDocument;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ProcessingStatus;
import com.neuknows.common.entity.enums.SourceType;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.PublicDocumentRepository;
import com.neuknows.core.service.VectorizationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminKnowledgeBaseService {

    private final PublicDocumentRepository documentRepository;
    private final VectorizationService vectorizationService;

    // 从 application.properties 读取文件存储路径
    @Value("${app.file.storage.path:./uploads/kb-public}")
    private String storagePath;

    @Transactional
    public DocumentMetadataDTO storeAndInitiateProcessing(MultipartFile file, SourceType sourceType, String sourceName, String topic, User uploader) {
        if (file.isEmpty()) throw new FileUploadException("上传的文档不能为空。");

        // 1. 存储文件到本地
        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + originalFilename;
        Path targetPath = Paths.get(storagePath).resolve(uniqueFilename).normalize();

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileUploadException("存储文件失败: " + originalFilename);
        }

        // 2. 在数据库中创建元数据记录
        PublicDocument doc = PublicDocument.builder()
                .fileName(originalFilename)
                .filePath(targetPath.toString())
                .sourceType(sourceType)
                .sourceName(sourceName)
                .topic(topic)
                .uploader(uploader)
                .processingStatus(ProcessingStatus.PENDING) // 初始状态为待处理
                .build();
        PublicDocument savedDoc = documentRepository.save(doc);

        // 3. 【核心】调用异步方法开始处理
        Map<String, Object> metadata = Map.of(
            "document_id", savedDoc.getId().toString(),
            "document_type", "public",
            "source_name", savedDoc.getSourceName(),
            "topic", savedDoc.getTopic(),
            "file_name", savedDoc.getFileName()
        );
        vectorizationService.processAndStoreAsync(savedDoc, metadata); // <- 改为这行

        return mapToDocumentMetadataDTO(savedDoc);
    }
    
    @Transactional(readOnly = true)
    public Page<DocumentMetadataDTO> getAllDocuments(Pageable pageable) {
        return documentRepository.findAll(pageable).map(this::mapToDocumentMetadataDTO);
    }

    @Transactional
    public void deleteDocument(Long documentId) {
        PublicDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("文档未找到, ID: " + documentId));
        
        // 构造元数据过滤器，用于从向量库中精确删除
        Map<String, Object> metadataFilter = Map.of(
                "document_id", doc.getId().toString(),
                "document_type", "public"
        );
        vectorizationService.deleteFromVectorStore(metadataFilter); // 调用改造后的删除方法

        // 从文件系统删除
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            // 记录日志，但即使文件删除失败，也继续删除数据库记录
            log.error("删除本地文件失败: {}", doc.getFilePath(), e);
        }
        
        documentRepository.delete(doc);
    }

    private DocumentMetadataDTO mapToDocumentMetadataDTO(PublicDocument doc) {
        return DocumentMetadataDTO.builder()
                .id(doc.getId())
                .fileName(doc.getFileName())
                .sourceType(doc.getSourceType())
                .sourceName(doc.getSourceName())
                .topic(doc.getTopic())
                .uploaderUsername(doc.getUploader().getUsername())
                .processingStatus(doc.getProcessingStatus())
                .errorMessage(doc.getErrorMessage())
                .createdAt(doc.getCreatedAt())
                .build();
    }
}