package com.example.roomit.ui.account

import androidx.compose.ui.res.painterResource
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.roomit.R
import com.example.roomit.data.ServerRepository
import com.example.roomit.data.ServerError
import kotlinx.coroutines.launch
import com.example.roomit.data.Session
import com.example.roomit.ui.components.focusFade
import com.example.roomit.ui.home.HomeImageSlot
import com.example.roomit.ui.home.HomeImages
import com.example.roomit.ui.theme.*

@Composable
internal fun AuthScreen(images: HomeImages, server: ServerRepository, onLogin: suspend (Session) -> Unit) {
    var signup by rememberSaveable { mutableStateOf(false) }
    var id by rememberSaveable { mutableStateOf("") }
    var registered by rememberSaveable { mutableStateOf(false) }
    key(signup) {
        var password by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var name by rememberSaveable { mutableStateOf("") }
        var email by rememberSaveable { mutableStateOf("") }
        val scope = rememberCoroutineScope()
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val scroll = rememberScrollState()
        var duplicateId by remember { mutableStateOf<String?>(null) }
        val idError = when {
            signup && duplicateId == id.trim() -> "이미 사용 중인 아이디입니다."
            signup && id.isNotEmpty() && id.trim().length !in 4..50 -> "아이디는 4~50자로 입력해 주세요."
            else -> null
        }
        val short = signup && password.isNotEmpty() && password.length < 6
        val mismatch = signup && confirm.isNotEmpty() && confirm != password
        val invalidEmail = signup && email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
        val ready = id.isNotBlank() && idError == null && password.isNotBlank() &&
            (!signup || (!short && confirm == password && name.isNotBlank() && email.isNotBlank() && !invalidEmail))
        BackHandler(enabled = signup) { signup = false }
        val title = if (signup) "회원가입" else "로그인"
        Column(
            Modifier.fillMaxSize().background(RoomitCream).safeDrawingPadding().imePadding()
                .verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (signup) {
                    IconButton({ signup = false }, Modifier.align(Alignment.CenterStart)) {
                        Icon(painterResource(R.drawable.ic_left), modifier = Modifier.size(18.dp), contentDescription = "뒤로가기", tint = RoomitBrown)
                    }
                }
                Text(title, color = RoomitBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            if (!signup) {
                // 이미지가 준비되기 전에도 입력란의 위치를 유지한다.
                Box(Modifier.fillMaxWidth().height(152.dp)) {
                    HomeImageSlot(
                        id = R.drawable.roomit_login,
                        images = images,
                        placeholder = {},
                        modifier = Modifier.fillMaxSize(),
                    ) { bitmap, focus ->
                        if (bitmap != null) {
                            Image(bitmap, null, Modifier.fillMaxSize().focusFade(focus))
                        }
                    }
                }
                Text("Roomit", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = RoomitBrown)
                Text(if (registered) "가입이 완료됐어요. 로그인해 주세요." else "나만의 공간을 완성해요", color = RoomitBrown)
            }
            AuthField("아이디", id, "아이디를 입력해 주세요", idError) {
                id = it
                duplicateId = null
                error = null
            }
            AuthField("비밀번호", password, if (signup) "6자 이상" else "비밀번호를 입력해 주세요",
                if (short) "비밀번호는 6자 이상이어야 해요." else null, KeyboardType.Password) {
                password = it
                error = null
            }
            if (signup) {
                AuthField("비밀번호 확인", confirm, "비밀번호를 다시 입력해 주세요",
                    if (mismatch) "비밀번호가 일치하지 않아요." else null, KeyboardType.Password) { confirm = it }
                AuthField("이름", name, "이름을 입력해 주세요") { name = it.take(50) }
                AuthField("이메일", email, "roomit@example.com",
                    if (invalidEmail) "이메일 형식을 확인해 주세요." else null, KeyboardType.Email) { email = it.take(100) }
            }
            error?.let { Text(it, color = RoomitError) }
            Button(
                onClick = {
                    val submittedId = id.trim()
                    id = submittedId
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            if (signup) {
                                server.signup(submittedId, password, name.trim(), email.trim())
                                registered = true
                                signup = false
                            } else {
                                onLogin(server.login(id, password))
                            }
                        } catch (e: ServerError) {
                            if (signup && e.isDuplicateLoginId) {
                                if (id.trim() == submittedId) {
                                    duplicateId = submittedId
                                    scroll.animateScrollTo(0)
                                }
                            } else {
                                error = e.message
                            }
                        } catch (e: java.io.IOException) {
                            error = "서버에 연결할 수 없습니다. 네트워크를 확인해 주세요."
                        } catch (e: com.google.gson.JsonParseException) {
                            error = "서버 응답을 확인할 수 없습니다."
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = ready && !busy,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(RoomitBrown, RoomitWhite,
                    disabledContainerColor = RoomitBrown.copy(alpha = .65f), disabledContentColor = RoomitWhite),
            ) {
                Text(if (busy) "처리 중…" else if (signup) "가입 완료" else "로그인", fontWeight = FontWeight.Bold)
            }
            TextButton(enabled = !busy, onClick = { registered = false; signup = !signup }) {
                Text(if (signup) "이미 계정이 있으신가요?  " else "아직 회원이 아니신가요?  ", color = RoomitGray600)
                Text(if (signup) "로그인" else "가입하기", color = RoomitBrown, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AuthField(
    label: String, value: String, hint: String, error: String? = null,
    type: KeyboardType = KeyboardType.Text, change: (String) -> Unit,
) {
    val secret = type == KeyboardType.Password
    var visible by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = RoomitBrown, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value, change, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(hint, color = RoomitGray600) },
            keyboardOptions = KeyboardOptions(keyboardType = type),
            visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (secret) {{ TextButton({ visible = !visible }) {
                Text(if (visible) "숨기기" else "보기", color = RoomitBrown)
            } }} else null,
            isError = error != null, shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RoomitWhite, unfocusedContainerColor = RoomitWhite,
                errorContainerColor = RoomitWhite, focusedTextColor = RoomitInk,
                unfocusedTextColor = RoomitInk, errorTextColor = RoomitInk,
                cursorColor = RoomitBrown, focusedBorderColor = RoomitBrown, unfocusedBorderColor = RoomitGray200,
            ),
        )
        if (error != null) Text(error, color = RoomitError, fontSize = 13.sp)
    }
}
