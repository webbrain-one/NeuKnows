package com.neuknows.knowledegebase.service;

import com.neuknows.common.entity.PersonalDocument;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.DocumentCategory;
import com.neuknows.common.entity.enums.ProcessingStatus;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.PersonalDocumentRepository;
import com.neuknows.core.service.VectorizationService;
import com.neuknows.knowledegebase.dto.PersonalDocumentMetadataDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PersonalKnowledgeBaseService {

    private final PersonalDocumentRepository personalDocumentRepository;
    private final VectorizationService vectorizationService;

    @Value("${app.file.storage.path.personal:./uploads/kb-personal}")
    private String storageBasePath;

    @Transactional
    public PersonalDocumentMetadataDTO storeAndInitiateProcessing(MultipartFile file, User currentUser) {
        if (file.isEmpty()) {
            throw new FileUploadException("上传的文档不能为空。");
        }

        // 1. 存储文件到用户专属目录
        Path userStoragePath = Paths.get(storageBasePath, String.valueOf(currentUser.getId()));
        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + originalFilename;
        Path targetPath = userStoragePath.resolve(uniqueFilename).normalize();

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("存储个人文档失败: {}", targetPath, e);
            throw new FileUploadException("存储文件失败: " + originalFilename);
        }

        // 2. 在数据库中创建元数据记录
        PersonalDocument doc = PersonalDocument.builder()
                .fileName(originalFilename)
                .filePath(targetPath.toString())
                .user(currentUser)
                .processingStatus(ProcessingStatus.PENDING)
                .category(DocumentCategory.GENERAL) 
                .build();
        PersonalDocument savedDoc = personalDocumentRepository.save(doc);

        // 3. 构造元数据并调用异步处理
        Map<String, Object> metadata = Map.of(
                "document_id", savedDoc.getId().toString(),
                "document_type", "personal",
                "user_id", currentUser.getId().toString(),
                "file_name", savedDoc.getFileName(),
                "category", savedDoc.getCategory().name() 
        );
        vectorizationService.processAndStoreAsync(savedDoc, metadata);

        return mapToDTO(savedDoc);
    }

    @Transactional(readOnly = true)
    public Page<PersonalDocumentMetadataDTO> getMyDocuments(Long userId, Pageable pageable) {
        Specification<PersonalDocument> spec = (root, query, cb) -> 
            cb.and(
                cb.equal(root.get("user").get("id"), userId),
                cb.equal(root.get("category"), DocumentCategory.GENERAL)
            );
        return personalDocumentRepository.findAll(spec, pageable).map(this::mapToDTO);
    }

    @Transactional
    public void deleteMyDocument(Long docId, Long userId) {
        Specification<PersonalDocument> spec = (root, query, cb) -> 
            cb.and(
                cb.equal(root.get("id"), docId),
                cb.equal(root.get("user").get("id"), userId),
                cb.equal(root.get("category"), DocumentCategory.GENERAL)
            );
        // 核心权限校验：使用 findByIdAndUserId 确保文档属于当前用户
        PersonalDocument doc = personalDocumentRepository.findOne(spec)
                .orElseThrow(() -> new ResourceNotFoundException("文档未找到或您无权操作, ID: " + docId));

        // 1. 从向量库删除
        Map<String, Object> metadataFilter = Map.of(
                "document_id", doc.getId().toString(),
                "document_type", "personal",
                "category", doc.getCategory().name()
        );
        vectorizationService.deleteFromVectorStore(metadataFilter);

        // 2. 从文件系统删除
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.error("删除个人本地文件失败: {}", doc.getFilePath(), e);
            // 记录日志，但流程继续
        }

        // 3. 从数据库删除
        personalDocumentRepository.delete(doc);
    }


    private PersonalDocumentMetadataDTO mapToDTO(PersonalDocument doc) {
        return PersonalDocumentMetadataDTO.builder()
                .id(doc.getId())
                .fileName(doc.getFileName())
                .processingStatus(doc.getProcessingStatus())
                .errorMessage(doc.getErrorMessage())
                .createdAt(doc.getCreatedAt())
                .build();
    }
}