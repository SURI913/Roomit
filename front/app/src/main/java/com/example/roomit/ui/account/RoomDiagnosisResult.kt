package com.example.roomit.ui.account

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.roomit.R

@Composable
internal fun RoomDiagnosisResult(
    photo: Bitmap,
    tags: List<String>,
    saving: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    DiagnosisLayout("내 방 진단 결과", onClose) { viewport, compact ->
        Image(
            bitmap = photo.asImageBitmap(),
            contentDescription = "진단한 방 사진",
            modifier = Modifier.align(Alignment.CenterHorizontally)
                .widthIn(max = (viewport * 0.64f).coerceAtLeast(248.dp))
                .fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(if (compact) 18.dp else 24.dp))
        Text(
            "우리 방의 스타일을 찾았어요", Modifier.fillMaxWidth(),
            color = colors.primary, fontSize = 20.sp, lineHeight = 28.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            "사진과 가장 잘 어울리는 스타일 순서예요.", Modifier.fillMaxWidth(),
            color = colors.primary, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEachIndexed { index, tag ->
                val first = index == 0
                Text(
                    tag,
                    Modifier.weight(1f)
                        .background(if (first) colors.primaryContainer else colors.secondaryContainer, CircleShape)
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    color = if (first) colors.onPrimaryContainer else colors.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (tag.length > 5) 12.sp else 15.sp,
                    lineHeight = 20.sp, textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (error != null) {
            Text(error, Modifier.padding(top = 12.dp), color = colors.error)
        }
        Row(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_room_lock), null, Modifier.size(17.dp), tint = colors.primary)
            Text("사진은 저장하지 않고 태그만 기기에 남겨요.", Modifier.padding(start = 6.dp),
                color = colors.primary, style = MaterialTheme.typography.bodySmall)
        }
        DiagnosisButton("스타일 태그 저장하기", R.drawable.ic_room_bookmark,
            ButtonDefaults.buttonColors(), onSave, enabled = !saving)
        Spacer(Modifier.height(10.dp))
        DiagnosisButton("저장하지 않고 닫기", null,
            ButtonDefaults.buttonColors(containerColor = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer), onClose, enabled = !saving)
    }
}
