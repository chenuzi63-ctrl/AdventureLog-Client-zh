package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.ChinaTransportModeOption
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.ui.components.RatingBar
import com.desarrollodroide.adventurelog.feature.ui.components.SectionCard
import com.desarrollodroide.adventurelog.feature.ui.components.StyledTextField
import com.desarrollodroide.adventurelog.feature.ui.components.date.DatePickerField
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun BasicInfoTransportationSection(
    formData: TransportationFormData,
    transportationTypes: List<String>,
    onFormDataChange: (TransportationFormData) -> Unit,
    /** The old in-card back arrow; the form's own header has Close now, so callers leave it out. */
    onNavigateBack: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(true) }
    val mode = formData.chinaMode

    SectionCard(
        title = "基本信息与国内交通扩展",
        icon = Icons.Outlined.Info,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        leadingContent = onNavigateBack?.let { back ->
            {
                IconButton(
                    onClick = back,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    ) {
        ChinaMiuixTheme {
            val colorScheme = MiuixTheme.colorScheme
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StyledTextField(
                    value = formData.name,
                    onValueChange = { onFormDataChange(formData.copy(name = it)) },
                    label = "行程交通名称（如 北京南 → 上海虹桥）",
                    icon = Icons.Outlined.Title
                )

                Text(
                    text = "国内出行方式",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChinaTransportModeOption.entries.forEach { option ->
                        val selected = option == mode
                        TransportModeChip(
                            label = option.label,
                            selected = selected,
                            onClick = { onFormDataChange(formData.withChinaMode(option)) },
                        )
                    }
                }

                // ── 按所选交通方式渐进式展开对应国内字段（严禁收集身份证/护照号） ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${mode.label}专属信息（选填）",
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                        )

                        AnimatedVisibility(visible = mode.showsCode) {
                            TextField(
                                value = formData.flightNumber,
                                onValueChange = { onFormDataChange(formData.copy(flightNumber = it)) },
                                label = mode.codeLabel,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedVisibility(visible = mode.showsWaitingArea) {
                            TextField(
                                value = formData.waitingArea,
                                onValueChange = { onFormDataChange(formData.copy(waitingArea = it)) },
                                label = mode.waitingAreaLabel,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedVisibility(visible = mode.showsGate || mode.showsSeat) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (mode.showsGate) {
                                    TextField(
                                        value = formData.gate,
                                        onValueChange = { onFormDataChange(formData.copy(gate = it)) },
                                        label = mode.gateLabel,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (mode.showsSeat) {
                                    TextField(
                                        value = formData.seat,
                                        onValueChange = { onFormDataChange(formData.copy(seat = it)) },
                                        label = mode.seatLabel,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = mode.showsBoardingTime) {
                            DatePickerField(
                                label = mode.boardingTimeLabel,
                                value = formData.boardingTime,
                                onValueChange = { onFormDataChange(formData.copy(boardingTime = it)) },
                                withTime = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedVisibility(visible = mode.showsHighwayDistanceNote) {
                            TextField(
                                value = formData.highwayOrDistanceNote,
                                onValueChange = { onFormDataChange(formData.copy(highwayOrDistanceNote = it)) },
                                label = mode.highwayNoteLabel,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        TextField(
                            value = formData.bookingNote,
                            onValueChange = { onFormDataChange(formData.copy(bookingNote = it)) },
                            label = mode.bookingNoteLabel,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                StyledTextField(
                    value = formData.link,
                    onValueChange = { onFormDataChange(formData.copy(link = it)) },
                    label = "预订或参考链接（可选）",
                    icon = Icons.Outlined.Link,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = "详细描述",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = formData.description,
                        onValueChange = { onFormDataChange(formData.copy(description = it)) },
                        placeholder = { androidx.compose.material3.Text("输入补充说明…") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        minLines = 3,
                        maxLines = 5
                    )
                }

                RatingBar(
                    rating = formData.rating,
                    onRatingChanged = { onFormDataChange(formData.copy(rating = it)) }
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun TransportModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val bgColor = if (selected) colorScheme.primary else colorScheme.secondaryContainer
    val textColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceContainer
    Box(
        modifier = Modifier
            .squircleBackground(color = bgColor, cornerRadius = 12.dp)
            .then(
                if (selected) Modifier else Modifier.squircleBorder(
                    width = 1.dp,
                    color = colorScheme.dividerLine,
                    cornerRadius = 12.dp,
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
        )
    }
}
