package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
@Schema(description = "FCM 기기 토큰 등록 요청")
public class DeviceTokenRequest {
    @NotBlank(message = "fcmToken은 필수입니다")
    @Schema(description = "앱에서 FirebaseMessaging.getToken()으로 받은 FCM 토큰", example = "fcm-token-from-app")
    private String fcmToken;
}
