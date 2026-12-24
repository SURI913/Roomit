package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "로그인 결과")
public class LoginResponse {
    @Schema(description = "JWT. 24시간 유효. 이후 요청에 Authorization: Bearer {token} 헤더로 보냅니다", example = "eyJhbGciOi...")
    private String token;
    @Schema(description = "회원 ID", example = "1")
    private Long userId;
    @Schema(description = "로그인 아이디", example = "roomit01")
    private String loginId;
    @Schema(description = "이름", example = "김루밋")
    private String name;
    @Schema(description = "이메일", example = "roomit@example.com")
    private String email;
}
