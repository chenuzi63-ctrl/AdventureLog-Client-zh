package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 基于 Miuix 0.9.4 [TextField] 封装的登录表单输入项：
 * 使用本地同步 [TextFieldValue] 草稿与在途队列防回弹机制，确保快速连续输入、
 * 中间插入或中文输入法组合态下绝不出现光标回跳，同时保留外部预填/清空同步能力。
 */
@Composable
internal fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    isError: Boolean,
    errorText: String,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    helperText: String? = null,
    inputFilter: ((String) -> String)? = null,
) {
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    val pendingSent = remember { ArrayDeque<String>() }

    LaunchedEffect(value) {
        if (value == fieldValue.text) {
            pendingSent.clear()
        } else {
            val echoIndex = pendingSent.indexOf(value)
            if (echoIndex >= 0) {
                repeat(echoIndex + 1) { pendingSent.removeFirst() }
            } else {
                pendingSent.clear()
                fieldValue = TextFieldValue(
                    text = value,
                    selection = TextRange(value.length),
                )
            }
        }
    }

    val fieldColors = if (isError) {
        TextFieldDefaults.textFieldColors(
            backgroundColor = MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
            labelColor = MiuixTheme.colorScheme.error,
            borderColor = MiuixTheme.colorScheme.error,
        )
    } else {
        TextFieldDefaults.textFieldColors()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = fieldValue,
            onValueChange = { incoming ->
                val filtered = inputFilter?.invoke(incoming.text) ?: incoming.text
                val nextValue = if (filtered == incoming.text) {
                    incoming
                } else {
                    TextFieldValue(
                        text = filtered,
                        selection = TextRange(incoming.selection.end.coerceAtMost(filtered.length)),
                    )
                }
                val textChanged = nextValue.text != fieldValue.text
                fieldValue = nextValue
                if (textChanged) {
                    if (pendingSent.size >= 32) pendingSent.removeFirst()
                    pendingSent.addLast(nextValue.text)
                    onValueChange(nextValue.text)
                }
            },
            label = label,
            singleLine = true,
            colors = fieldColors,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            leadingIcon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isError) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantActions
                    },
                    modifier = Modifier
                        .padding(start = 14.dp, end = 8.dp)
                        .size(20.dp),
                )
            },
            trailingIcon = trailingIcon,
            modifier = modifier.fillMaxWidth(),
        )

        val message = when {
            isError && errorText.isNotBlank() -> errorText
            !isError && !helperText.isNullOrBlank() -> helperText
            else -> null
        }
        if (message != null) {
            Text(
                text = message,
                style = MiuixTheme.textStyles.footnote1,
                color = if (isError) {
                    MiuixTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
                modifier = Modifier.padding(start = 6.dp, top = 5.dp),
            )
        }
    }
}
