package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun SimpleMapMarker(
    color: Color,
    emoji: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        // 柔和阴影
        Icon(
            imageVector = ChinaIcons.Location,
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .offset(x = 1.dp, y = 1.dp),
            tint = Color.Black.copy(alpha = 0.28f)
        )

        // 主标点图标
        Icon(
            imageVector = ChinaIcons.Location,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = color
        )

        // 内圈分类徽章
        Box(
            modifier = Modifier
                .size(20.dp)
                .offset(y = (-6).dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            when {
                emoji != null -> {
                    Text(
                        text = emoji,
                        fontSize = 13.sp
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}
