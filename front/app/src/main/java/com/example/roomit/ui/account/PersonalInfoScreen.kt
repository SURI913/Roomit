package com.example.roomit.ui.account

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.roomit.data.ServerError
import com.example.roomit.data.Session
import com.example.roomit.ui.components.Frame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class ProfileForm(session: Session, name: String, email: String, validEmail: (String) -> Boolean) {
    val newName = name.trim()
    val newEmail = email.trim()
    private val changed = newName != session.name || newEmail != session.email
    val nameError = if (newName.length !in 1..50) "이름은 1~50자로 입력해 주세요." else null
    val emailError = when {
        newEmail.length > 100 -> "이메일은 100자 이하로 입력해 주세요."
        !validEmail(newEmail) -> "이메일 형식을 확인해 주세요."
        else -> null
    }
    val canSave = changed && nameError == null && emailError == null
}

@Composable
internal fun PersonalInfoScreen(
    session: Session,
    back: () -> Unit,
    onSave: suspend (String, String) -> Unit,
    saved: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(session.name) }
    var email by rememberSaveable { mutableStateOf(session.email) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val form = ProfileForm(session, name, email) { Patterns.EMAIL_ADDRESS.matcher(it).matches() }
    BackHandler(enabled = saving) {}
    Frame("개인정보 관리", back = { if (!saving) back() }) {
        Text("이름", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            name, { name = it; error = null }, Modifier.fillMaxWidth(),
            singleLine = true, enabled = !saving, isError = form.nameError != null,
        )
        form.nameError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Text("이메일", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            email, { email = it; error = null }, Modifier.fillMaxWidth(),
            singleLine = true, enabled = !saving, isError = form.emailError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        form.emailError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            enabled = form.canSave && !saving,
            onClick = {
                if (saving) return@Button
                saving = true
                error = null
                scope.launch {
                    try {
                        onSave(form.newName, form.newEmail)
                        saved()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = (e as? ServerError)?.message ?: "저장하지 못했습니다. 다시 시도해 주세요."
                    } finally {
                        saving = false
                    }
                }
            },
        ) { Text(if (saving) "저장 중…" else "저장하기") }
        Spacer(Modifier.imePadding())
    }
}
