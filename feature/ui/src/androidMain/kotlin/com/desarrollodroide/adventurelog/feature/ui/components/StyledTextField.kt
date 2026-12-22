package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    /**
     * How tall a multi-line field starts. The caller's height modifier lands on the wrapping
     * Column, not on the field, so setting it there gave a one-line box with an empty gap
     * underneath it.
     */
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    errorMessage: String = "",
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            useLabelAsPlaceholder = false,
            modifier = if (singleLine) {
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
            } else {
                Modifier.fillMaxWidth()
            },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
            keyboardOptions = keyboardOptions,
            leadingIcon = if (singleLine) {
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isError) colors.error else colors.onSurfaceVariantActions,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            } else {
                null
            },
            cornerRadius = 14.dp,
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = colors.secondaryContainer,
                labelColor = if (isError) colors.error else colors.onSurfaceVariantSummary,
                borderColor = if (isError) colors.error else colors.primary,
            ),
        )
        if (isError && errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = colors.error,
                style = MiuixTheme.textStyles.footnote1,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp),
            )
        }
    }
}
