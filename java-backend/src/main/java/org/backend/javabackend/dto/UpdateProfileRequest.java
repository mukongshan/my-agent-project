package org.backend.javabackend.dto;

import lombok.Data;

/**
 * 更新个人资料请求（昵称、头像等，均为可选）
 */
@Data
public class UpdateProfileRequest {
    private String nickname;
    private String avatar;
}
