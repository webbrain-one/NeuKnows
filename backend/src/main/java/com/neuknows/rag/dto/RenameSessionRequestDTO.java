package com.neuknows.rag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RenameSessionRequestDTO {

    @NotBlank(message = "新标题不能为空")
    @Size(max = 100, message = "标题长度不能超过100个字符")
    private String newTitle;
}
