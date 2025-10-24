package com.neuknows.admin.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.admin.dto.UploadResultDTO;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.VerificationData;
import com.neuknows.common.entity.enums.Gender;
import com.neuknows.common.entity.enums.StudentType;
import com.neuknows.common.entity.enums.VerificationType;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.repository.VerificationDataRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j // 使用 Slf4j 进行日志记录
public class AdminVerificationService {

    private final VerificationDataRepository verificationDataRepository;

    @Transactional
    public UploadResultDTO processVerificationFileUpload(MultipartFile file, User uploader) {
        if (file.isEmpty()) {
            throw new FileUploadException("上传的文件不能为空。");
        }
        // 简单的文件类型校验
        String contentType = file.getContentType();
        if (!"text/csv".equals(contentType)) {
            throw new FileUploadException("文件类型不支持，请上传CSV格式的文件。");
        }

        List<String> errorMessages = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;

        // CSV文件头定义，必须与文件内容一致
        String[] HEADERS = {"type", "identifier", "name", "gender", "department", "student_type"};

        try (BufferedReader fileReader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)); CSVParser csvParser = new CSVParser(fileReader,
                CSVFormat.DEFAULT.builder().setHeader(HEADERS).setSkipHeaderRecord(true).build())) {

            for (CSVRecord csvRecord : csvParser) {
                try {
                    String typeStr = csvRecord.get("type").toUpperCase();
                    String identifier = csvRecord.get("identifier");
                    String name = csvRecord.get("name");
                    String genderStr = csvRecord.get("gender");
                    String department = csvRecord.get("department");
                    String studentTypeStr = csvRecord.get("student_type");

                    // 简单的数据校验
                    if (identifier == null || identifier.isBlank() || name == null || name.isBlank()) {
                        throw new IllegalArgumentException("学号/工号或姓名不能为空。");
                    }
                    VerificationType type = VerificationType.valueOf(typeStr);

                    // 检查数据是否已存在，避免重复插入
                    if (!verificationDataRepository.existsByVerificationTypeAndIdentifierValue(type, identifier)) {
                        VerificationData data = VerificationData.builder()
                                .verificationType(type)
                                .identifierValue(identifier)
                                .fullName(name)
                                .gender(genderStr != null && !genderStr.isBlank() ? Gender.valueOf(genderStr.toUpperCase()) : Gender.UNKNOWN)
                                .department(department)
                                .studentType(studentTypeStr != null && !studentTypeStr.isBlank() ? StudentType.valueOf(studentTypeStr.toUpperCase()) : null)
                                .uploader(uploader)
                                .isUsed(false)
                                .build();
                        verificationDataRepository.save(data);
                        successCount++;
                    } else {
                        // 如果数据已存在，也算作一种“失败”或跳过
                        failureCount++;
                        errorMessages.add("记录已存在，已跳过: " + identifier);
                    }
                } catch (IllegalArgumentException e) {
                    failureCount++;
                    errorMessages.add("行号 " + csvRecord.getRecordNumber() + " 处理失败: " + e.getMessage());
                    log.error("CSV record processing failed on line {}: {}", csvRecord.getRecordNumber(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse CSV file", e);
            throw new FileUploadException("解析CSV文件失败: " + e.getMessage());
        }

        return UploadResultDTO.builder()
                .successCount(successCount)
                .failureCount(failureCount)
                .errorMessages(errorMessages)
                .build();
    }
}
