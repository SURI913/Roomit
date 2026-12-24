package com.ssafy.roomit.push;

import java.util.List;
import java.util.Map;

/** 푸시 알림 발송. 실제 구현은 FcmPushSender (Firebase 키가 없으면 로그만 남김) */
public interface PushSender {
    /** @return 발송에 성공한 토큰 수 */
    int send(List<String> tokens, String title, String body, Map<String, String> data);
}
