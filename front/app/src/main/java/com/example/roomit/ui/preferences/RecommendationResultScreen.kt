package com.example.roomit.ui.preferences

import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roomit.ui.components.*

@Composable
internal fun RecommendationResultScreen(
    model: PreferenceFlowViewModel,
    results: RecommendationResultViewModel,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    detail: (Long) -> Unit,
) {
    with(model) {
        val input = recommendationRequest()
        var retry by remember { mutableIntStateOf(0) }
        LaunchedEffect(input, retry) {
            if (input != null && results.result == null) results.request(input)
        }
        val result = results.result
        val loading = input != null && result == null && !results.failed
        Frame(
            title = "방 스타일 추천",
            topActions = {
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_plus), "추천 결과 닫기", Modifier.size(17.dp).rotate(45f))
                }
            },
            action = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                        Text("조건 수정하기")
                    }
                    Button(
                        enabled = !loading && input != null,
                        onClick = { results.reset(); retry++ },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("다시 추천받기") }
                }
            },
        ) {
            if (!result?.products.isNullOrEmpty()) {
                SectionTitle("내 방에 맞는 가구를 찾았어요")
            }
            Text((listOf(space, roomSize) + needs).filter { it.isNotBlank() }.joinToString(" · "))
            budget?.let { Text("예산 ${it.label}") }
            when {
                input == null -> Text("예산을 다시 선택해 주세요.")
                loading -> CircularProgressIndicator()
                result == null -> Text("추천을 불러오지 못했어요. 다시 시도해 주세요.")
                else -> {
                    if (result.summary.isNotBlank()) {
                        SectionTitle("AI 추천")
                        Card(Modifier.fillMaxWidth()) {
                            Text(result.summary, Modifier.padding(16.dp))
                        }
                    }
                    SectionTitle("추천 상품")
                    if (result.products.isEmpty()) Text("선택 조건에 맞는 상품이 없어요.")
                    ProductRows(result.products, detail)
                }
            }
        }
    }
}
