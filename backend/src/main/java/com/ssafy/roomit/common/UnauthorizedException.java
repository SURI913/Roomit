package com.ssafy.roomit.common;

/** 토큰이 없거나 잘못되었거나 만료됨 (401) */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
