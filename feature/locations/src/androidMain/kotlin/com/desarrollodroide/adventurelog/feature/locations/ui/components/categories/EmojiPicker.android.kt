package com.desarrollodroide.adventurelog.feature.locations.ui.components.categories

import android.view.ContextThemeWrapper
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView
import com.desarrollodroide.adventurelog.feature.locations.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 分类表情选择器，基于 AndroidX `EmojiPickerView` 与纯 Miuix 0.9.4 `Card` 容器。
 */
@Composable
fun EmojiPicker(
    modifier: Modifier = Modifier,
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainerHigh,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
        ),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                val themedContext = ContextThemeWrapper(ctx, R.style.EmojiPickerStyle)
                object : FrameLayout(themedContext) {
                    val emojiPicker = EmojiPickerView(themedContext).apply {
                        emojiGridColumns = 9
                        setOnEmojiPickedListener { item ->
                            onEmojiSelected(item.emoji)
                            onDismiss()
                        }
                    }

                    init {
                        addView(
                            emojiPicker,
                            LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }

                    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return false
                    }

                    override fun onTouchEvent(event: MotionEvent): Boolean {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return super.onTouchEvent(event)
                    }
                }
            },
        )
    }
}
