package com.neuknows.teacher.controller;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.teacher.dto.*;
import com.neuknows.teacher.service.TeacherAssistanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teacher")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class TeacherController {

    private final TeacherAssistanceService teacherAssistanceService;

    @PostMapping("/generate-questions")
    public ResponseEntity<ApiResponse<QuestionGenerationResponseDTO>> generateQuestions(
            @RequestBody QuestionGenerationRequestDTO request,
            @AuthenticationPrincipal User currentUser
    ) {
        QuestionGenerationResponseDTO response = teacherAssistanceService.generateQuestions(request, currentUser);
        return ResponseEntity.ok(ApiResponse.success("试题生成成功", response));
    }

    @PostMapping("/generate-syllabus")
    public ResponseEntity<ApiResponse<SyllabusGenerationResponseDTO>> generateSyllabus(
            @RequestBody SyllabusGenerationRequestDTO request,
            @AuthenticationPrincipal User currentUser
    ) {
        SyllabusGenerationResponseDTO response = teacherAssistanceService.generateSyllabus(request, currentUser);
        return ResponseEntity.ok(ApiResponse.success("教学大纲生成成功", response));
    }
}
