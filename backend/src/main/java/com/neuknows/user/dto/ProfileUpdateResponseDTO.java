package com.neuknows.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // 如果 accessToken 为 null，则不返回该字段
public class ProfileUpdateResponseDTO {

    private UserProfileDTO userProfile;

    private String accessToken; // 用于存放新签发的 JWT
}
