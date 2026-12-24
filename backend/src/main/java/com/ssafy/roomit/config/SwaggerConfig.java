package com.ssafy.roomit.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.core.io.Resource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
                        .addSchemas("ErrorResponse", errorSchema()))
                .info(new Info()
                        .title("Roomit API")
                        .description("""
                                AR 가구 배치 O2O 앱 '루밋' 백엔드 API 명세입니다.

                                **공통 응답 형식**
                                성공: `{ "status": 200, "message": "success", "data": ... }`
                                목록: `data` 안에 `{ items, totalCount, page, size }` (page는 1부터)
                                삭제·로그아웃: 204, 본문 없음
                                오류: `{ "status": 404, "message": "...", "data": null, "error": { "code": "NOT_FOUND", "message": "..." } }`

                                **오류 코드**
                                400 `INVALID_REQUEST`, `VALIDATION_FAILED` / 401 `UNAUTHORIZED` / 403 `FORBIDDEN` / 404 `NOT_FOUND` / 405 `METHOD_NOT_ALLOWED` / 415 `UNSUPPORTED_MEDIA_TYPE` / 500 `INTERNAL_ERROR`

                                **인증**
                                로그인이 필요한 API(장바구니, 주문, 내 정보, 로그아웃, 관심상품, 기기 토큰, 재고 변경, 후기 작성·수정·삭제, 내 취향, 추천 이력)는 `Authorization: Bearer {JWT}` 헤더가 필요합니다.
                                로그인 응답의 토큰을 오른쪽 위 **Authorize** 버튼에 넣으면 Swagger에서 바로 호출할 수 있습니다.
                                """)
                        .version("1.0.0"));
    }

    /** 실제로 돌려주는 상태 코드를 명세에 채웁니다. 본문이 없는 성공은 204, 오류는 공통 오류 형식으로 표시합니다. */
    @Bean
    public OperationCustomizer responseCodes() {
        return (operation, handler) -> {
            ApiResponses responses = operation.getResponses();
            ResolvableType body = ResolvableType.forMethodReturnType(handler.getMethod()).getGeneric(0);
            if (body.resolve() == Void.class) {
                responses.remove("200");
                responses.addApiResponse("204", new ApiResponse().description("성공 (본문 없음)"));
            } else if (body.resolve() == Resource.class) {
                responses.get("200").setContent(new Content().addMediaType("model/gltf-binary",
                        new MediaType().schema(new StringSchema().format("binary"))));
            }
            responses.forEach((code, r) -> {
                if ("OK".equals(r.getDescription())) r.setDescription("성공");
                if ("Created".equals(r.getDescription())) r.setDescription("새로 만듦");
            });

            TreeSet<Integer> errors = new TreeSet<>();
            boolean hasInput = operation.getRequestBody() != null
                    || (operation.getParameters() != null && !operation.getParameters().isEmpty());
            if (hasInput) errors.add(400);
            if (operation.getSecurity() != null && !operation.getSecurity().isEmpty()) errors.add(401);
            ApiErrors extra = handler.getMethodAnnotation(ApiErrors.class);
            if (extra != null) for (int code : extra.value()) errors.add(code);
            errors.forEach(code -> responses.addApiResponse(String.valueOf(code), errorResponse(code)));
            return operation;
        };
    }

    private static ApiResponse errorResponse(int status) {
        String[] info = switch (status) {
            case 400 -> new String[]{"요청 값이 올바르지 않음", "INVALID_REQUEST", "요청 값이 올바르지 않습니다"};
            case 401 -> new String[]{"토큰이 없거나 만료·잘못됨", "UNAUTHORIZED", "로그인이 필요합니다 (Authorization: Bearer {JWT})"};
            case 403 -> new String[]{"권한 없음 (다른 사람의 것)", "FORBIDDEN", "권한이 없습니다"};
            case 404 -> new String[]{"대상을 찾을 수 없음", "NOT_FOUND", "찾을 수 없습니다"};
            default -> throw new IllegalArgumentException("명세에 없는 오류 코드: " + status);
        };
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("status", status);
        example.put("message", info[2]);
        example.put("data", null);
        example.put("error", Map.of("code", info[1], "message", info[2]));
        return new ApiResponse().description(info[0]).content(new Content().addMediaType("application/json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse")).example(example)));
    }

    private static Schema<?> errorSchema() {
        return new ObjectSchema().description("오류 응답")
                .addProperty("status", new IntegerSchema().description("HTTP 상태 코드와 같은 값"))
                .addProperty("message", new StringSchema().description("사용자에게 보여 줄 수 있는 오류 메시지"))
                .addProperty("data", new ObjectSchema().nullable(true).description("항상 null"))
                .addProperty("error", new ObjectSchema()
                        .addProperty("code", new StringSchema().description("오류 코드"))
                        .addProperty("message", new StringSchema().description("오류 메시지")));
    }
}
