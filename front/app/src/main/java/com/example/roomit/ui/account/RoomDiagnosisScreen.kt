package com.example.roomit.ui.account

import android.Manifest
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.roomit.ml.RoomStyleClassifier
import com.example.roomit.ui.components.Frame
import kotlinx.coroutines.*
import java.io.File

internal fun roomStyleTags(labels: List<String>): List<String> =
    labels.map { it.trim().removePrefix("#").trim() }
        .filter { it.isNotEmpty() && '|' !in it }
        .distinct().take(3)

@Composable
internal fun RoomDiagnosisScreen(
    classifier: RoomStyleClassifier,
    onClose: () -> Unit,
    onSave: suspend (List<String>) -> Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var tags by remember { mutableStateOf(emptyList<String>()) }
    var saving by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun read(uri: Uri, temporary: File? = null) {
        error = null
        busy = true
        scope.launch {
            try {
                photo = withContext(Dispatchers.IO) { decodeRoomPhoto(context.contentResolver, uri) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "사진을 읽지 못했어요. 다른 사진을 선택해 주세요."
            } finally {
                temporary?.delete()
                busy = false
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) read(uri)
    }
    val camera = rememberLauncherForActivityResult(TakePicture()) { ok ->
        val file = capturePath?.let(::File)
        capturePath = null
        if (ok && file != null) read(Uri.fromFile(file), file) else file?.delete()
    }

    fun takePhoto() {
        try {
            val dir = File(context.cacheDir, "room-camera").apply { mkdirs() }
            val file = File.createTempFile("room", ".jpg", dir)
            capturePath = file.path
            camera.launch(FileProvider.getUriForFile(context, context.packageName + ".roomcamera", file))
        } catch (_: Exception) {
            capturePath?.let { File(it).delete() }
            capturePath = null
            error = "카메라를 열 수 없어요. 갤러리에서 선택해 주세요."
        }
    }
    val image = photo
    if (image != null && tags.isNotEmpty()) {
        RoomDiagnosisResult(
            photo = image,
            tags = tags,
            saving = saving,
            error = error,
            onClose = onClose,
            onSave = {
                saving = true
                error = null
                scope.launch {
                    try {
                        if (!onSave(tags)) error = "저장하지 못했어요. 다시 시도해 주세요."
                    } finally {
                        saving = false
                    }
                }
            },
        )
        return
    }
    if (image == null && !busy) {
        RoomPhotoGuide(
            error = error,
            onClose = onClose,
            onCamera = {
                error = null
                if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    takePhoto()
                } else {
                    error = "촬영하려면 설정에서 카메라 권한을 허용해 주세요. 갤러리도 이용할 수 있어요."
                }
            },
            onGallery = {
                error = null
                gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            },
        )
        return
    }
    Frame(if (busy) "내 방 진단" else "사진 확인", back = onClose) {
        when {
            busy -> Column(Modifier.fillMaxWidth().padding(top = 112.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)) {
                CircularProgressIndicator()
                Text(if (image == null) "사진을 불러오고 있어요" else "AI가 방 사진을 분석 중이에요")
                TextButton(onClick = onClose) { Text("취소") }
            }
            image != null -> {
                Image(image.asImageBitmap(), "선택한 방 사진", Modifier.fillMaxWidth().heightIn(max = 360.dp))
                Button(onClick = {
                    error = null
                    busy = true
                    scope.launch {
                        try {
                            tags = withContext(Dispatchers.Default) { roomStyleTags(classifier.classify(image)) }
                            if (tags.isEmpty()) error = "스타일을 찾지 못했어요. 다른 사진을 선택해 주세요."
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            error = "분석하지 못했어요. 다시 시도해 주세요."
                        } finally {
                            busy = false
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("이 기기에서 AI 진단 받기") }
                DiagnosisButton(
                    label = "다른 사진 고르기",
                    icon = null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    action = { photo = null; error = null },
                )
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

private fun decodeRoomPhoto(resolver: ContentResolver, uri: Uri): Bitmap {
    fun stream() = requireNotNull(resolver.openInputStream(uri))
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize = 1 }
    stream().use { BitmapFactory.decodeStream(it, null, options) }
    require(options.outWidth > 0 && options.outHeight > 0)
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1600) {
        options.inSampleSize *= 2
    }
    options.inJustDecodeBounds = false
    val bitmap = stream().use { requireNotNull(BitmapFactory.decodeStream(it, null, options)) }
    val orientation = stream().use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }
    val matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(270f); postScale(-1f, 1f) }
        }
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
