package com.ssafy.roomit.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.AndroidConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * FCM 발송. secrets.yml 의 fcm.credentials-path 에 Firebase 서비스 계정 JSON 경로가 있으면 실제로 보내고,
 * 없으면 서버가 죽지 않도록 로그만 남깁니다(시연 중 키가 없어도 API는 동작).
 */
@Slf4j
@Component
public class FcmPushSender implements PushSender {

    private final FirebaseMessaging messaging;

    public FcmPushSender(@Value("${fcm.credentials-path:}") String credentialsPath) {
        this.messaging = init(credentialsPath);
    }

    private static FirebaseMessaging init(String path) {
        if (path == null || path.isBlank()) {
            log.info("FCM 키 경로(fcm.credentials-path)가 없어 푸시는 로그로만 남깁니다");
            return null;
        }
        try (InputStream in = path.startsWith("classpath:")
                ? FcmPushSender.class.getResourceAsStream("/" + path.substring("classpath:".length()))
                : new FileInputStream(path)) {
            if (in == null) throw new IllegalStateException("파일을 찾을 수 없습니다: " + path);
            FirebaseApp app = FirebaseApp.getApps().isEmpty()
                    ? FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(GoogleCredentials.fromStream(in)).build())
                    : FirebaseApp.getInstance();
            log.info("FCM 초기화 완료");
            return FirebaseMessaging.getInstance(app);
        } catch (Exception e) {
            log.warn("FCM 초기화 실패, 푸시는 로그로만 남깁니다: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public int send(List<String> tokens, String title, String body, Map<String, String> data) {
        if (tokens.isEmpty()) return 0;
        if (messaging == null) {
            log.info("[푸시-로그] 대상 {}개 | {} | {} | {}", tokens.size(), title, body, data);
            return 0;
        }
        try {
            MulticastMessage message = MulticastMessage.builder()
                    .addAllTokens(tokens)
                    // 백그라운드에서도 앱이 수신 기록을 남기고 시스템 알림을 생성한다.
                    .setAndroidConfig(AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH).build())
                    .putData("title", title)
                    .putData("body", body)
                    .putAllData(data)
                    .build();
            BatchResponse res = messaging.sendEachForMulticast(message);
            log.info("FCM 발송: 성공 {} / 실패 {}", res.getSuccessCount(), res.getFailureCount());
            return res.getSuccessCount();
        } catch (Exception e) {
            log.warn("FCM 발송 실패: {}", e.getMessage());
            return 0;
        }
    }
}
