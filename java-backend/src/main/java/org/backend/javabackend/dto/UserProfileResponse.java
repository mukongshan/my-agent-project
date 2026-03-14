package org.backend.javabackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private String userId;
    private String phone;
    private String nickname;
    private String avatar;
    /** 会员标识，与前端 UserProfile.memberTag 对齐，暂无业务可返回空串 */
    private String memberTag;
}
