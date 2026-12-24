package com.example.roomit.ml

/**
 * 방 스타일 분류 결과에서 상위 K개를 한글 태그로 돌려줍니다.
 *
 * rawOutput: 모델 출력 uint8 배열 (크기 8). 값 / 256f 가 확률입니다.
 * labels:    room_style_labels.txt 를 한 줄씩 읽은 리스트 (모델 출력 순서와 같음)
 *
 * 사용 예)
 *   val chips = StyleTopK.top(rawOutput, labels, k = 3)
 *   // chips = [StyleChip("코지", 0.41f), StyleChip("내추럴", 0.22f), StyleChip("모던", 0.14f)]
 *   // 화면에 칩 3개를 보여 주고, 사용자가 고른 것을 추천 API의 styleTags 에 넣어 보냅니다.
 */
data class StyleChip(val label: String, val probability: Float)

object StyleTopK {
    private val KOREAN = mapOf(
        "minimal" to "미니멀", "natural" to "내추럴", "modern" to "모던", "nordic" to "북유럽",
        "vintage" to "앤틱", "industrial" to "인더스트리얼", "cozy" to "코지", "colorful" to "컬러풀"
    )

    fun top(rawOutput: ByteArray, labels: List<String>, k: Int = 3): List<StyleChip> =
        rawOutput.mapIndexed { i, b -> StyleChip(KOREAN[labels[i]] ?: labels[i], (b.toInt() and 0xFF) / 256f) }
            .sortedByDescending { it.probability }
            .take(k)
}
