package com.neuknows.student.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.student.dto.ResumeAnalysisRequestDTO;
import com.neuknows.common.entity.User;
import com.neuknows.knowledegebase.dto.PersonalDocumentMetadataDTO;
import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.student.dto.PhotoQaResponseDTO;
import com.neuknows.student.dto.ResumeAnalysisResponseDTO;
import com.neuknows.student.service.StudentQnaService;
import com.neuknows.student.service.StudentResumeService;
import com.neuknows.student.service.StudentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/student")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')") // 确保只有学生能访问
public class StudentController {

    private final StudentService studentService;
    private final StudentQnaService studentQnaService;
    private final StudentResumeService studentResumeService;

    @PostMapping("/academic-records/upload")
    public ResponseEntity<ApiResponse<PersonalDocumentMetadataDTO>> uploadAcademicRecord(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser) {

        PersonalDocumentMetadataDTO metadata = studentService.uploadAcademicRecord(file, currentUser);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success("教务文件已接收，开始后台处理", metadata));
    }

    @PostMapping("/academic-records/query")
    public ResponseEntity<ApiResponse<RagQueryResponse>> queryAcademicInfo(
            @Valid @RequestBody RagQueryRequest request,
            @AuthenticationPrincipal User currentUser) {

        RagQueryResponse response = studentService.queryMyAcademicInfo(request, currentUser);
        return ResponseEntity.ok(ApiResponse.success("查询成功", response));
    }

    @GetMapping("/academic-records")
    public ResponseEntity<ApiResponse<Page<PersonalDocumentMetadataDTO>>> getMyAcademicRecords(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        Page<PersonalDocumentMetadataDTO> records = studentService.getMyAcademicRecords(currentUser.getId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("教务文件列表获取成功", records));
    }

    @DeleteMapping("/academic-records/{docId}")
    public ResponseEntity<ApiResponse<Void>> deleteMyAcademicRecord(
            @PathVariable Long docId,
            @AuthenticationPrincipal User currentUser) {

        studentService.deleteMyAcademicRecord(docId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("教务文件已成功删除"));
    }

    @PostMapping("/qna/ask")
    public ResponseEntity<ApiResponse<PhotoQaResponseDTO>> askQuestionWithPhoto(
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "question", required = false) String question,
            @RequestParam(value = "sessionId", required = false) String sessionId,
            @AuthenticationPrincipal User currentUser) {

        PhotoQaResponseDTO response = studentQnaService.processQuestion(image, question, sessionId, currentUser);
        return ResponseEntity.ok(ApiResponse.success("解答成功", response));
    }

    @PostMapping("/resume/analyze")
    public ResponseEntity<ApiResponse<ResumeAnalysisResponseDTO>> analyzeResume(
            @RequestParam(value = "resumeFile", required = false) MultipartFile resumeFile,
            @RequestParam(value = "resumeText", required = false) String resumeText,
            @RequestParam("jobDescription") String jobDescription,
            @RequestParam(value = "sessionId", required = false) String sessionId,
            @AuthenticationPrincipal User currentUser
    ) {
        // 创建并填充新的请求 DTO
        ResumeAnalysisRequestDTO requestDTO = new ResumeAnalysisRequestDTO();
        requestDTO.setResumeFile(resumeFile);
        requestDTO.setResumeText(resumeText);
        requestDTO.setJobDescription(jobDescription);
        requestDTO.setSessionId(sessionId);

        ResumeAnalysisResponseDTO analysisResult = studentResumeService.analyze(requestDTO, currentUser);
        return ResponseEntity.ok(ApiResponse.success("简历分析成功", analysisResult));
    }
}
