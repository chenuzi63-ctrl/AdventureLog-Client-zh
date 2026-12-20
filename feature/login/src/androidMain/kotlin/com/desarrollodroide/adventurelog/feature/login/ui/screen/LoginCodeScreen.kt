package com.desarrollodroide.adventurelog.feature.login.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.login.localizeLoginMessage
import com.desarrollodroide.adventurelog.feature.login.model.LoginUiState
import com.desarrollodroide.adventurelog.feature.login.ui.components.KeyboardDismissible
import com.desarrollodroide.adventurelog.feature.login.ui.components.LoginButton
import com.desarrollodroide.adventurelog.feature.login.ui.components.LoginField
import com.desarrollodroide.adventurelog.feature.login.ui.components.LoginLoadingOverlay
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.platform.PlatformBackHandler
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * 两步验证登录页（纯 Miuix 0.9.4 实现）：输入验证器应用中的 6 位动态验证码或 8 位恢复码。
 */
@Composable
internal fun LoginCodeScreen(
    state: LoginUiState.CodeRequired,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val localizedError = remember(state.error) { localizeLoginMessage(state.error) }

    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    PlatformBackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SmallTopAppBar(
                title = "两步验证",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ChinaIcons.Back,
                            contentDescription = "返回登录",
                            tint = colors.onSurface,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        KeyboardDismissible(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .overScrollVertical()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .squircleBackground(
                                        color = colors.primary.copy(alpha = 0.14f),
                                        cornerRadius = 18.dp,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ChinaIcons.Lock,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append("两步验证\n")
                                    withStyle(SpanStyle(color = colors.primary)) { append("最后一步") }
                                },
                                style = MiuixTheme.textStyles.title1.copy(
                                    fontSize = 30.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "你的账号已开启两步验证，请输入 6 位验证码（来自你的验证器应用）。",
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            insideMargin = PaddingValues(18.dp),
                        ) {
                            LoginField(
                                value = state.code,
                                onValueChange = onCodeChange,
                                label = "验证码",
                                icon = ChinaIcons.Lock,
                                isError = localizedError.isNotEmpty(),
                                errorText = localizedError,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { onVerify() }),
                                inputFilter = { raw -> raw.filter { it.isDigit() }.take(8) },
                                modifier = Modifier.focusRequester(focus),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "无法访问验证器应用？也可以输入 8 位恢复码。",
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Spacer(Modifier.height(18.dp))
                            LoginButton(
                                onClickLoginButton = onVerify,
                                text = "验证",
                                enabled = !state.verifying,
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        TextButton(
                            text = "返回登录",
                            onClick = onBack,
                            colors = ButtonDefaults.textButtonColors(
                                color = Color.Transparent,
                                textColor = colors.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        )
                    }
                }

                LoginLoadingOverlay(
                    visible = state.verifying,
                    message = "正在验证…",
                )
            }
        }
    }
}

@Preview
@Composable
private fun LoginCodeScreenPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        LoginCodeScreen(
            state = LoginUiState.CodeRequired(code = "1234"),
            onCodeChange = {},
            onVerify = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun LoginCodeScreenErrorDarkPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Dark) {
        LoginCodeScreen(
            state = LoginUiState.CodeRequired(code = "123456", error = "验证码不正确。"),
            onCodeChange = {},
            onVerify = {},
            onBack = {},
        )
    }
}
