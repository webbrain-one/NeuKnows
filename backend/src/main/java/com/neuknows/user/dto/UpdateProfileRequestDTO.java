package com.neuknows.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequestDTO {

    @Size(min = 3, max = 50, message = "用户名长度必须在 3 到 50 个字符之间")
    private String username; // 可选，不传则不修改

    private String avatarUrl; // 可选，不传则不修改
}
