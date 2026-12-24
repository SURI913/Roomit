package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "로그인 요청")
public class LoginRequest {

    @Schema(description = "로그인 아이디", example = "roomit01")
    @NotBlank(message = "아이디는 필수입니다")
    private String loginId;

    @Schema(description = "비밀번호", example = "roomit1234")
    @NotBlank(message = "비밀번호는 필수입니다")
    private String password;
}
