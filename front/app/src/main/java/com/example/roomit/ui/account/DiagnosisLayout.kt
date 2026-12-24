package com.example.roomit.ui.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.roomit.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiagnosisLayout(
    title: String,
    onClose: () -> Unit,
    content: @Composable ColumnScope.(viewport: androidx.compose.ui.unit.Dp, compact: Boolean) -> Unit,
) {
    val ink = MaterialTheme.colorScheme.primary
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(painterResource(R.drawable.ic_left), "뒤로 가기", Modifier.size(18.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(titleContentColor = ink, navigationIconContentColor = ink),
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            // Keep the actions reachable on short screens and with enlarged system fonts.
            val viewport = maxHeight
            val compact = viewport < 600.dp
            Column(
                Modifier.widthIn(max = 492.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = viewport).padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 12.dp),
            ) {
                content(viewport, compact)
            }
        }
    }
}

@Composable
internal fun DiagnosisButton(
    label: String,
    icon: Int?,
    colors: ButtonColors,
    action: () -> Unit,
    enabled: Boolean = true,
) {
    Button(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(18.dp), colors = colors) {
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(23.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
