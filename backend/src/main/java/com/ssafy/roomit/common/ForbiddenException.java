package com.ssafy.roomit.common;

/** 로그인은 했지만 권한이 없음 (403). 예: 다른 사람의 후기 수정 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
