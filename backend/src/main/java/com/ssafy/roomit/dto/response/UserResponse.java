package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
@Schema(description = "회원 정보")
public class UserResponse {
    @Schema(description = "회원 ID", example = "1")
    private Long userId;
    @Schema(description = "로그인 아이디", example = "roomit01")
    private String loginId;
    @Schema(description = "이름", example = "김루밋")
    private String name;
    @Schema(description = "이메일", example = "roomit@example.com")
    private String email;
    @Schema(description = "가입 시각 (ISO 8601)", example = "2026-12-23T15:30:00")
    private LocalDateTime createdAt;

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getUserId(),
                user.getLoginId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt()
        );
    }
}
