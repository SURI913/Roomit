package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
@Schema(description = "후기 작성·수정 요청")
public class ReviewRequest {
    @NotNull(message = "rating은 필수입니다")
    @Min(value = 1, message = "별점은 1~5 사이여야 합니다")
    @Max(value = 5, message = "별점은 1~5 사이여야 합니다")
    @Schema(description = "별점 (1~5 정수)", example = "5")
    private Integer rating;

    @NotBlank(message = "content는 필수입니다")
    @Size(max = 1000, message = "후기는 1000자까지 쓸 수 있습니다")
    @Schema(description = "후기 내용 (1000자 이내)", example = "색감이 사진과 같고 튼튼해요")
    private String content;
}
