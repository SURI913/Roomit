package com.ssafy.roomit.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Swagger 명세에 표시할 오류 상태 코드. 400(요청 값)과 401(로그인)은 SwaggerConfig가 자동으로 붙입니다. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiErrors {
    int[] value();
}
