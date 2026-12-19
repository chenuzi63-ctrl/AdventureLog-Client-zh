package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.components.SectionCard
import com.desarrollodroide.adventurelog.feature.ui.components.date.DatePickerField
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * F2 景点/停靠点中国化预约与游览扩展表单区块。
 *
 * 开启「需要提前预约」后渐进展开预约平台与 24 小时制预约时间，严禁出现身份证/护照号输入框。
 */
@Composable
fun ScenicChinaExtSection(
    formData: LocationFormData,
    onFormDataChange: (LocationFormData) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(formData.hasChinaLocationExt()) {
        mutableStateOf(true)
    }

    SectionCard(
        title = "预约与游览信息（国内扩展）",
        icon = Icons.Outlined.EventAvailable,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        ChinaMiuixTheme {
            val colorScheme = MiuixTheme.colorScheme
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "需要提前预约",
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceContainer,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "开启后填写预约渠道与预约时段（请勿填写身份证/护照号）",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = colorScheme.onSurfaceContainerVariant,
                                )
                            }
                            Switch(
                                checked = formData.reservationRequired,
                                onCheckedChange = { checked ->
                                    onFormDataChange(formData.copy(reservationRequired = checked))
                                },
                            )
                        }

                        AnimatedVisibility(visible = formData.reservationRequired) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TextField(
                                    value = formData.reservationPlatform,
                                    onValueChange = {
                                        onFormDataChange(formData.copy(reservationPlatform = it))
                                    },
                                    label = "预约平台（如 官方微信小程序 / 公众号）",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                DatePickerField(
                                    label = "预约时间（24 小时制）",
                                    value = formData.reservationTime,
                                    onValueChange = {
                                        onFormDataChange(formData.copy(reservationTime = it))
                                    },
                                    withTime = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                TextField(
                    value = formData.openingHours,
                    onValueChange = { onFormDataChange(formData.copy(openingHours = it)) },
                    label = "开放时间（如 08:30-17:00，周一闭馆）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                TextField(
                    value = formData.ticketPriceNote,
                    onValueChange = { onFormDataChange(formData.copy(ticketPriceNote = it)) },
                    label = "门票价格备注（如 旺季 60 元 / 学生半价）",
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
