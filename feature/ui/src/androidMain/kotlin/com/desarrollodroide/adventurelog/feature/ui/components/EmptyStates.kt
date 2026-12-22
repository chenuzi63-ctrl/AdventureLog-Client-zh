package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adventurelog.china.ui.components.ChinaIconBadge
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * A centred message that the pull-to-refresh around it can still be pulled over.
 *
 * A plain `Box` does not pass drag gestures up to a surrounding pull-to-refresh container, so an
 * empty list could not be refreshed at all.
 */
@Composable
fun PullableStateBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(32.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun NoSearchResultsState(
    searchQuery: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    StateMessage(
        icon = ChinaIcons.Search,
        container = colors.secondaryContainer,
        content = colors.onSecondaryContainer,
        title = "未找到相关结果",
        body = "没有匹配“$searchQuery”的结果",
        modifier = modifier,
    )
}

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    StateMessage(
        icon = ChinaIcons.Info,
        container = colors.errorContainer,
        content = colors.onErrorContainer,
        title = "出了点问题",
        body = message,
        modifier = modifier,
    ) {
        if (onRetry != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColorsPrimary(),
                minHeight = 48.dp,
            ) {
                Icon(
                    imageVector = ChinaIcons.Refresh,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "重试",
                    style = MiuixTheme.textStyles.button,
                    color = colors.onPrimary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StateMessage(
    icon: ImageVector,
    container: Color,
    content: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChinaIconBadge(
                icon = icon,
                size = 80.dp,
                iconSize = 36.dp,
                cornerRadius = 24.dp,
                tint = content,
                containerColor = container,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = AdventureType.display(28.sp),
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            action()
        }
    }
}
