package com.ssafy.roomit.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 키(gpt.api-key)는 secrets.yml(gitignore)에, 주소·모델은 application.yml 에 둡니다. README 참고.
 * 키가 비어 있으면 추천 API는 규칙 기반(FALLBACK)으로 동작합니다.
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "gpt")
public class GeminiProperties {
    private String apiKey = "";
    private String model = "gemini-3.5-flash";
    private int timeoutSeconds = 20;
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    /** gemini(기본) 또는 openai. 비워 두면 base-url 에 openai 가 들어 있는지로 자동 판단합니다 */
    private String provider = "";
}
