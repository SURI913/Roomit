package com.example.roomit.ui.components

import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun RoomitTopBar(
    title: String,
    query: String = "",
    onQueryChange: ((String) -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    logo: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 8.dp),
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surface, contentColor = colors.primary) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
            ).heightIn(min = 64.dp).padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (logo != null) {
                logo()
                Spacer(Modifier.width(8.dp))
            }
            val heading: @Composable () -> Unit = {
                Text(
                    title, style = MaterialTheme.typography.headlineSmall,
                    fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (onQueryChange != null || onSearch != null) {
                ExpandableSearchField(query, onQueryChange, onSearch, Modifier.weight(1f), collapsedTitle = heading)
            } else {
                Box(Modifier.weight(1f)) { heading() }
            }
            actions()
        }
    }
}

@Composable
internal fun NotificationButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_bell), "알림", Modifier.size(21.dp))
    }
}
