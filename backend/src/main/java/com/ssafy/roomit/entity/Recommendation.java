package com.ssafy.roomit.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "recommendation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recommendation_id")
    private Long recommendationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "room_type", length = 50)
    private String roomType;

    @Column(name = "style_tags", length = 500)
    private String styleTags;

    // Gemini에 보낸 요약
    @Column(name = "prompt_summary", columnDefinition = "TEXT")
    private String promptSummary;

    // 추천된 상품 ID 목록 (JSON 문자열)
    @Column(name = "result_product_ids", length = 500)
    private String resultProductIds;

    // Gemini 응답 원문
    @Column(name = "result_text", columnDefinition = "TEXT")
    private String resultText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
