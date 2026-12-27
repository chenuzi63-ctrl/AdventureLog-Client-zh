package com.adventurelog.china.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 首页天气卡片角落与地点搜索页共用的轻量纯 Miuix 胶囊入口。
 * 仅在未配置个人高德 WebService Key 时展示。
 */
@Composable
fun AmapEnhancePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "高德增强",
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        border = BorderStroke(0.5.dp, colors.primary.copy(alpha = 0.25f)),
        modifier = modifier.heightIn(min = 28.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = ChinaIcons.Tune,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 设置页顶部「配置高德 WebService Key」引导卡片（纯 Miuix 0.9.4）。
 *
 * - 未配置：醒目展示双源免配置说明与高德增强收益，提供配置弹窗与教程入口。
 * - 已配置：收起醒目引导，转为轻量「高德增强已启用（点击管理/更换）」条目。
 */
@Composable
fun AmapKeyGuideCard(
    hasKey: Boolean,
    onConfigureClick: () -> Unit,
    onTutorialClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    if (hasKey) {
        Card(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
        ) {
            ArrowPreference(
                title = "高德增强已启用",
                summary = "点击管理、测试有效性或更换个人 Key",
                startAction = {
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(32.dp)
                            .squircleBackground(
                                color = colors.primary.copy(alpha = 0.14f),
                                cornerRadius = 9.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Ok,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                onClick = onConfigureClick,
            )
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(18.dp),
            colors = CardDefaults.defaultColors(
                color = colors.primaryContainer.copy(alpha = 0.55f),
                contentColor = colors.onSurfaceContainer,
            ),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = onConfigureClick,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .squircleBackground(
                                color = colors.primary.copy(alpha = 0.18f),
                                cornerRadius = 12.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Map,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "配置高德 WebService Key",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "可选增强 · 仅保存在本机",
                            style = MiuixTheme.textStyles.footnote2,
                            color = colors.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Text(
                    text = "默认已免配置支持 Open-Meteo 天气与 OSM 搜索；填入个人高德 Key 可解锁高德实况天气、国内 POI 联想与区县逆地理。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceContainer,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onConfigureClick,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "立即配置",
                            style = MiuixTheme.textStyles.button,
                            color = colors.onPrimary,
                        )
                    }
                    TextButton(
                        text = "申请教程",
                        onClick = onTutorialClick,
                        modifier = Modifier.weight(1f),
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

/**
 * 统一的高德 WebService Key 配置底部弹窗（纯 Miuix `TopLevelBottomSheet`）。
 * 支持输入 Key、显隐切换、测试有效性、保存、清除以及内置折叠申请教程。
 */
@Composable
fun AmapKeyConfigSheet(
    show: Boolean,
    hasKey: Boolean,
    savedKey: String,
    isTesting: Boolean,
    isSaving: Boolean,
    validationMessage: String?,
    validationSuccess: Boolean?,
    onTestKey: (String) -> Unit,
    onSaveKey: (String) -> Unit,
    onClearKey: () -> Unit,
    onDismissRequest: () -> Unit,
    onDraftChanged: () -> Unit = {},
) {
    var draftKey by remember { mutableStateOf(savedKey) }
    var revealKey by remember { mutableStateOf(false) }
    var tutorialExpanded by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(show, savedKey) {
        if (show) {
            draftKey = savedKey
            revealKey = false
        }
    }

    val colors = MiuixTheme.colorScheme
    val trimmed = draftKey.trim()
    val busy = isTesting || isSaving

    TopLevelBottomSheet(
        show = show,
        title = "高德 WebService Key",
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "默认已免配置支持 Open-Meteo 天气与 OSM 搜索；填入个人高德 Key 可解锁高德实况天气、国内 POI 联想与区县逆地理。",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )

            TextField(
                value = draftKey,
                onValueChange = {
                    draftKey = it
                    onDraftChanged()
                },
                label = "请输入高德 Web服务 Key",
                useLabelAsPlaceholder = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                visualTransformation = if (revealKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                leadingIcon = {
                    Icon(
                        imageVector = ChinaIcons.Lock,
                        contentDescription = null,
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(18.dp),
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (draftKey.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    draftKey = ""
                                    onDraftChanged()
                                },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = ChinaIcons.Clear,
                                    contentDescription = "清空输入",
                                    tint = colors.onSurfaceVariantActions,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { revealKey = !revealKey },
                            modifier = Modifier.padding(end = 6.dp).size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (revealKey) ChinaIcons.Hide else ChinaIcons.Show,
                                contentDescription = if (revealKey) "隐藏 Key" else "显示 Key",
                                tint = colors.onSurfaceVariantActions,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (!validationMessage.isNullOrBlank()) {
                val ok = validationSuccess == true
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = if (ok) {
                                colors.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                colors.errorContainer.copy(alpha = 0.65f)
                            },
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (ok) ChinaIcons.Ok else ChinaIcons.Info,
                            contentDescription = null,
                            tint = if (ok) colors.primary else colors.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = validationMessage,
                            style = MiuixTheme.textStyles.footnote1,
                            color = if (ok) colors.onPrimaryContainer else colors.onErrorContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onTestKey(trimmed) },
                    enabled = trimmed.isNotEmpty() && !busy,
                    modifier = Modifier.weight(1f),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(text = "测试中…", style = MiuixTheme.textStyles.button)
                    } else {
                        Text(text = "测试有效性", style = MiuixTheme.textStyles.button)
                    }
                }
                Button(
                    onClick = { onSaveKey(trimmed) },
                    enabled = trimmed.isNotEmpty() && !busy,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = if (isSaving) "保存中…" else "保存 Key",
                        style = MiuixTheme.textStyles.button,
                        color = colors.onPrimary,
                    )
                }
            }

            if (hasKey) {
                TextButton(
                    text = "清除已保存的 Key",
                    onClick = { confirmClear = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(
                        textColor = colors.error,
                    ),
                )
            }

            HorizontalDivider(
                color = colors.dividerLine.copy(alpha = 0.5f),
                modifier = Modifier.padding(top = 4.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tutorialExpanded = !tutorialExpanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Help,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "如何申请高德 WebService Key",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceContainer,
                    )
                }
                Icon(
                    imageVector = if (tutorialExpanded) ChinaIcons.ExpandLess else ChinaIcons.ExpandMore,
                    contentDescription = if (tutorialExpanded) "收起教程" else "展开教程",
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(
                visible = tutorialExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                AmapKeyTutorialSteps()
            }
        }
    }

    TopLevelDialog(
        show = confirmClear,
        title = "清除高德 Key？",
        summary = "清除后将自动回退至免配置的 Open-Meteo 天气与 OSM 地点搜索，不影响已有记录。",
        onDismissRequest = { confirmClear = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { confirmClear = false },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "确认清除",
                onClick = {
                    confirmClear = false
                    onClearKey()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(
                    color = colors.error,
                    textColor = colors.onError,
                ),
            )
        }
    }
}

/**
 * 独立的「如何申请高德 WebService Key」教程弹窗（纯 Miuix `TopLevelDialog`）。
 */
@Composable
fun AmapKeyGuideDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onOpenConfig: (() -> Unit)? = null,
) {
    TopLevelDialog(
        show = show,
        title = "如何申请高德 WebService Key",
        summary = "个人免费配额即可满足日常旅行天气与国内 POI 搜索需求。",
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AmapKeyTutorialSteps()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "知道了",
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )
                if (onOpenConfig != null) {
                    TextButton(
                        text = "去填入 Key",
                        onClick = {
                            onDismissRequest()
                            onOpenConfig()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AmapKeyTutorialSteps() {
    val colors = MiuixTheme.colorScheme
    val steps = listOf(
        "1. 前往高德开放平台（lbs.amap.com）登录或注册个人开发者账号。",
        "2. 进入「应用管理 → 我的应用」，点击「创建新应用」（名称可随意填写，如「旅迹」）。",
        "3. 在新建应用下点击「添加 Key」，服务平台务必选择「Web服务」（不要选 Android 平台）。",
        "4. 提交后复制生成的 Key 字符串，粘贴到本应用输入框中，点击「测试有效性」即可验证。",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .squircleBackground(
                color = colors.surfaceContainerHigh,
                cornerRadius = 14.dp,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        steps.forEach { step ->
            Text(
                text = step,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceContainer,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "提示：Key 仅保存在本机数据库，不会上传至任何第三方服务器；如遇到「10009」提示，请确认所选服务平台为「Web服务」。",
            style = MiuixTheme.textStyles.footnote2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}
