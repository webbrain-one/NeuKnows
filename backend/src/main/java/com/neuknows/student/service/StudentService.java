package com.neuknows.student.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.common.entity.PersonalDocument;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.DocumentCategory;
import com.neuknows.common.entity.enums.ProcessingStatus;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.repository.PersonalDocumentRepository;
import com.neuknows.core.service.VectorizationService;
import com.neuknows.knowledegebase.dto.PersonalDocumentMetadataDTO;
import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.rag.service.RagService;
import com.neuknows.rag.service.SessionManagementService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentService {

    private final PersonalDocumentRepository personalDocumentRepository;
    private final VectorizationService vectorizationService;
    private final RagService ragService;
    private final SessionManagementService sessionManagementService;

    @Value("${app.file.storage.path.personal:./uploads/kb-personal}")
    private String storageBasePath;

    private static final List<String> ALLOWED_ACADEMIC_FILE_TYPES = List.of(
            "application/vnd.ms-excel", // .xls
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // .xlsx
            "application/pdf" // .pdf
    );

    @Transactional
    public PersonalDocumentMetadataDTO uploadAcademicRecord(MultipartFile file, User currentUser) {
        if (file.isEmpty())
            throw new FileUploadException("上传的文件不能为空。");
        if (!ALLOWED_ACADEMIC_FILE_TYPES.contains(file.getContentType())) {
            throw new FileUploadException("文件格式不支持，请上传Excel或PDF文件。");
        }

        Path userStoragePath = Paths.get(storageBasePath, String.valueOf(currentUser.getId()));
        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + originalFilename;
        Path targetPath = userStoragePath.resolve(uniqueFilename).normalize();

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("存储教务文件失败: {}", targetPath, e);
            throw new FileUploadException("存储文件失败: " + originalFilename);
        }

        PersonalDocument doc = PersonalDocument.builder()
                .fileName(originalFilename)
                .filePath(targetPath.toString())
                .user(currentUser)
                .category(DocumentCategory.ACADEMIC_RECORDS)
                .processingStatus(ProcessingStatus.PENDING)
                .build();
        PersonalDocument savedDoc = personalDocumentRepository.save(doc);

        // 异步处理
        vectorizationService.processAndStoreAsync(savedDoc, createMetadataForVector(savedDoc));
        return mapToDTO(savedDoc);
    }

    public RagQueryResponse queryMyAcademicInfo(RagQueryRequest request, User currentUser) {
        // 校验用户是否已上传并处理完成教务文件
        Specification<PersonalDocument> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("user").get("id"), currentUser.getId()),
                cb.equal(root.get("category"), DocumentCategory.ACADEMIC_RECORDS),
                cb.equal(root.get("processingStatus"), ProcessingStatus.COMPLETED));
        boolean hasReadyRecords = personalDocumentRepository.count(spec) > 0;

        if (!hasReadyRecords) {
            throw new InvalidRequestException("请先上传您的教务文件并等待处理完成。");
        }

        // 使用 SessionManagementService 来创建或获取会话
        String sessionId = sessionManagementService.manageSession(
                request.getSessionId(),
                currentUser,
                SessionType.ACADEMIC_QUERY, // 传入专属的会话类型
                request.getQuestion());
        request.setSessionId(sessionId); // 将确定的 sessionId 设置回 request

        // 为RAG查询注入特制的过滤器
        request.setFilterExpression(String.format(
                "document_type == 'personal' && user_id == '%s' && category == 'ACADEMIC_RECORDS'",
                currentUser.getId()));

        return ragService.queryCombined(request, currentUser);
    }

    @Transactional(readOnly = true)
    public Page<PersonalDocumentMetadataDTO> getMyAcademicRecords(Long userId, Pageable pageable) {
        Specification<PersonalDocument> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("user").get("id"), userId),
                cb.equal(root.get("category"), DocumentCategory.ACADEMIC_RECORDS));
        return personalDocumentRepository.findAll(spec, pageable).map(this::mapToDTO);
    }

    @Transactional
    public void deleteMyAcademicRecord(Long docId, Long userId) {
        Specification<PersonalDocument> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("id"), docId),
                cb.equal(root.get("user").get("id"), userId),
                cb.equal(root.get("category"), DocumentCategory.ACADEMIC_RECORDS));

        PersonalDocument doc = personalDocumentRepository.findOne(spec)
                .orElseThrow(() -> new InvalidRequestException("教务文件未找到或您无权操作。"));

        vectorizationService.deleteFromVectorStore(createMetadataForVector(doc));
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.error("删除个人教务本地文件失败: {}", doc.getFilePath(), e);
        }
        personalDocumentRepository.delete(doc);
    }

    private Map<String, Object> createMetadataForVector(PersonalDocument doc) {
        return Map.of(
                "document_id", doc.getId().toString(),
                "document_type", "personal",
                "user_id", doc.getUser().getId().toString(),
                "file_name", doc.getFileName(),
                "category", doc.getCategory().name());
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