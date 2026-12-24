package com.ssafy.roomit.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 앱의 FCM 토큰 등록(F17). 같은 토큰이 있으면 주인과 시간만 갱신해서 중복 행을 만들지 않습니다. */
@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private final JdbcTemplate jdbc;

    @Transactional
    public void register(Long userId, String fcmToken) {
        String token = fcmToken.trim();
        int updated = jdbc.update("UPDATE device_token SET user_id = ?, updated_at = CURRENT_TIMESTAMP WHERE fcm_token = ?",
                userId, token);
        if (updated == 0) {
            jdbc.update("INSERT INTO device_token (user_id, fcm_token, updated_at) VALUES (?, ?, CURRENT_TIMESTAMP)",
                    userId, token);
        }
    }

    /** 로그아웃: 이 사용자의 기기 토큰을 지워 더 이상 알림이 가지 않게 합니다 */
    @Transactional
    public void removeAll(Long userId) {
        jdbc.update("DELETE FROM device_token WHERE user_id = ?", userId);
    }
}
