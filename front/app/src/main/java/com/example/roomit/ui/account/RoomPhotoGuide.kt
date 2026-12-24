package com.example.roomit.ui.account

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.roomit.R
import com.example.roomit.ui.theme.RoomitBrown
import com.example.roomit.ui.theme.RoomitYellow

@Composable
internal fun RoomPhotoGuide(
    error: String?,
    onClose: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.primary
    DiagnosisLayout("내 방 진단", onClose) { viewport, compact ->
        val illustrationWidth = (viewport * 0.52f).coerceIn(232.dp, 460.dp)
        Text("내 방은 어떤 스타일일까요?", color = ink, fontSize = 23.sp,
            lineHeight = 31.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("사진 한 장으로 내 방 스타일을 알아보세요.", color = ink,
            style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(if (compact) 8.dp else 18.dp))
        Image(
            painterResource(R.drawable.room_photo_guide),
            "방 모서리에서 소파와 테이블, 바닥까지 한눈에 담은 촬영 예시",
            Modifier.align(Alignment.CenterHorizontally).width(illustrationWidth)
                .aspectRatio(1.5f).clip(RoundedCornerShape(16.dp)),
        )
        Spacer(Modifier.height(if (compact) 10.dp else 20.dp))
        Text("이런 사진이 좋아요", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        listOf("방 전체가 한눈에 보이는 사진", "가구와 바닥이 함께 보이는 사진", "밝고 선명한 사진").forEach { tip ->
            Row(Modifier.padding(top = if (compact) 5.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_check), null,
                    Modifier.size(20.dp).background(RoomitYellow, CircleShape).padding(4.dp),
                    tint = RoomitBrown)
                Text(tip, Modifier.padding(start = 10.dp), color = ink, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        if (error != null) {
            Text(error, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
        }
        Row(Modifier.align(Alignment.CenterHorizontally).padding(top = if (compact) 10.dp else 20.dp, bottom = if (compact) 7.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_room_lock), null, Modifier.size(17.dp), tint = ink)
            Text("사진은 기기 밖으로 전송되지 않아요.", Modifier.padding(start = 6.dp),
                color = ink, style = MaterialTheme.typography.bodySmall)
        }
        DiagnosisButton("카메라로 촬영", R.drawable.ic_room_camera, ButtonDefaults.buttonColors(), onCamera)
        Spacer(Modifier.height(10.dp))
        DiagnosisButton("갤러리에서 선택", R.drawable.ic_room_gallery,
            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer), onGallery)
    }
}
