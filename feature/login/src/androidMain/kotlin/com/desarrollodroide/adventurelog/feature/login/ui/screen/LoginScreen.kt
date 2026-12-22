package com.desarrollodroide.adventurelog.feature.login.ui.screen

import android.content.ActivityNotFoundException
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.LoginUseCase
import com.desarrollodroide.adventurelog.core.model.SignInProvider
import com.desarrollodroide.adventurelog.feature.login.localizeLoginMessage
import com.desarrollodroide.adventurelog.feature.login.model.LoginFormState
import com.desarrollodroide.adventurelog.feature.login.model.LoginUiState
import com.desarrollodroide.adventurelog.feature.login.ui.components.KeyboardDismissible
import com.desarrollodroide.adventurelog.feature.login.ui.components.LoginButton
import com.desarrollodroide.adventurelog.feature.login.ui.components.LoginLoadingOverlay
import com.desarrollodroide.adventurelog.feature.login.ui.components.PasswordTextField
import com.desarrollodroide.adventurelog.feature.login.ui.components.RememberSessionSection
import com.desarrollodroide.adventurelog.feature.login.ui.components.ServerUrlTextField
import com.desarrollodroide.adventurelog.feature.login.ui.components.UserTextField
import com.desarrollodroide.adventurelog.feature.login.ui.navigation.LoginNavigator
import com.desarrollodroide.adventurelog.feature.login.viewmodel.LoginViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.LvjiBrandIcon
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.network.pointsAtLocalNetwork
import com.desarrollodroide.adventurelog.feature.ui.network.rememberLocalNetworkAccess
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import com.desarrollodroide.adventurelog.feature.login.UNENCRYPTED_CONNECTION
import com.desarrollodroide.adventurelog.feature.login.shouldWarnPublicHttp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/** How long the server address stays unchanged before the app takes it as typed. */
private const val ADDRESS_SETTLED_MS = 1_200L

private const val LOCAL_NETWORK_HINT =
    "无法连接服务器，请检查地址和网络连接。如果服务器位于局域网，" +
        "还需要在手机的应用设置中开启「附近设备」权限。"

@Composable
fun LoginScreenRoute(
    viewModel: LoginViewModel,
    navigator: LoginNavigator
) {
    val loginUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginFormState by viewModel.loginFormState.collectAsStateWithLifecycle()
    val settingsRepository = koinInject<SettingsRepository>()
    val themeMode by settingsRepository.getThemeMode().collectAsStateWithLifecycle()
    val useDynamicColors by settingsRepository.getUseDynamicColors().collectAsStateWithLifecycle()
    val context = LocalContext.current

    // A provider sign-in opens the system browser in a Custom Tab: the provider's page, its
    // password manager and passkeys, never a WebView the app could read.
    LaunchedEffect(viewModel) {
        viewModel.browserRequests.collect { url ->
            try {
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, url.toUri())
            } catch (e: ActivityNotFoundException) {
                viewModel.browserUnavailable()
            }
        }
    }

    // Android 17 keeps the app off the local network until the user allows it, and a self-hosted
    // server is usually there. The question is asked when the address leads to it; the answer never
    // decides whether to try - a refusal still tries, and says what to change if nothing answers.
    val localNetwork = rememberLocalNetworkAccess()
    val scope = rememberCoroutineScope()
    var askedUnprompted by rememberSaveable { mutableStateOf(false) }
    var askedForThisAttempt by remember { mutableStateOf(false) }
    var askedAfterFailure by rememberSaveable { mutableStateOf(false) }
    var checkingAddress by remember { mutableStateOf(false) }

    // The first thing sent to a typed address is the question about its providers, long before
    // Sign in: someone who signs in with one has no other button to press. Once per visit.
    LaunchedEffect(loginFormState.serverUrl) {
        if (askedUnprompted || localNetwork.granted) return@LaunchedEffect
        delay(ADDRESS_SETTLED_MS)
        val formShown = viewModel.uiState.value.let { it is LoginUiState.Empty || it is LoginUiState.Error }
        if (formShown && pointsAtLocalNetwork(loginFormState.serverUrl)) {
            askedUnprompted = true
            localNetwork.request { granted -> if (granted) viewModel.retryProviders() }
        }
    }

    val signIn: () -> Unit = {
        if (!checkingAddress && viewModel.validateForm()) {
            checkingAddress = true
            scope.launch {
                val ask = !localNetwork.granted && pointsAtLocalNetwork(viewModel.loginFormState.value.serverUrl)
                checkingAddress = false
                askedForThisAttempt = ask
                if (ask) {
                    localNetwork.request { granted ->
                        if (granted) viewModel.retryProviders()
                        viewModel.login()
                    }
                } else {
                    viewModel.login()
                }
            }
        }
    }

    // The address did not look local and still nothing answered (a name the lookup missed, a range
    // Android counts and this app does not): ask now, and try again if the answer is yes.
    LaunchedEffect(loginUiState) {
        val unreachable = (loginUiState as? LoginUiState.Error)?.message == LoginUseCase.CANNOT_REACH_SERVER
        if (unreachable && !localNetwork.granted && !askedForThisAttempt && !askedAfterFailure) {
            askedAfterFailure = true
            localNetwork.request { granted ->
                if (granted) {
                    viewModel.retryProviders()
                    viewModel.login()
                }
            }
        }
    }

    // Without the permission "can't reach the server" may be Android's doing, and only the user
    // can change that: after two refusals Android no longer asks.
    val shownUiState = remember(loginUiState) {
        val unreachable = (loginUiState as? LoginUiState.Error)?.message == LoginUseCase.CANNOT_REACH_SERVER
        if (unreachable && !localNetwork.granted) LoginUiState.Error(LOCAL_NETWORK_HINT) else loginUiState
    }

    LoginScreen(
        loginUiState = shownUiState,
        loginFormState = loginFormState,
        onNavigateToHome = { navigator.goToHome() },
        onUserNameChange = viewModel::updateUserName,
        onPasswordChange = viewModel::updatePassword,
        onServerUrlChange = viewModel::updateServerUrl,
        onCheckedRememberSessionChange = viewModel::updateRememberSession,
        onClickLoginButton = signIn,
        clearErrors = viewModel::clearErrors,
        onLoginCodeChange = viewModel::updateLoginCode,
        onVerifyLoginCode = viewModel::verifyLoginCode,
        onCancelLoginCode = viewModel::cancelLoginCode,
        onProviderClick = viewModel::signInWithProvider,
        themeMode = themeMode,
        useDynamicColors = useDynamicColors,
    )
}

@Composable
internal fun LoginScreen(
    loginUiState: LoginUiState,
    loginFormState: LoginFormState,
    onNavigateToHome: () -> Unit,
    onUserNameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onCheckedRememberSessionChange: (Boolean) -> Unit,
    onClickLoginButton: () -> Unit,
    clearErrors: () -> Unit,
    onLoginCodeChange: (String) -> Unit = {},
    onVerifyLoginCode: () -> Unit = {},
    onCancelLoginCode: () -> Unit = {},
    onProviderClick: (SignInProvider) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.AUTO,
    useDynamicColors: Boolean = false,
) {
    ChinaMiuixTheme(
        themeMode = themeMode,
        useDynamicColors = useDynamicColors,
        keyColor = if (useDynamicColors) null else ChinaMiuixDefaultKeyColor,
    ) {
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(loginUiState) {
            if (loginUiState is LoginUiState.Success) {
                onNavigateToHome.invoke()
            } else if (loginUiState is LoginUiState.Error) {
                clearErrors()
                val localized = localizeLoginMessage(loginUiState.message)
                if (localized.isNotBlank()) {
                    snackbarHostState.showSnackbar(
                        message = localized,
                        withDismissAction = true,
                        duration = SnackbarDuration.Indefinite,
                    )
                }
            }
        }

        if (loginUiState is LoginUiState.CheckingSession) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            size = 34.dp,
                            strokeWidth = 3.5.dp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "正在检查登录状态…",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            return@ChinaMiuixTheme
        }

        if (loginUiState is LoginUiState.Success) {
            return@ChinaMiuixTheme
        }

        if (loginUiState is LoginUiState.CodeRequired) {
            LoginCodeScreen(
                state = loginUiState,
                onCodeChange = onLoginCodeChange,
                onVerify = onVerifyLoginCode,
                onBack = onCancelLoginCode,
            )
            return@ChinaMiuixTheme
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    state = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding(),
                )
            },
        ) {
            KeyboardDismissible(
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ContentViews(
                        loginFormState = loginFormState,
                        onUserNameChange = onUserNameChange,
                        onPasswordChange = onPasswordChange,
                        onServerUrlChange = onServerUrlChange,
                        onCheckedRememberSessionChange = onCheckedRememberSessionChange,
                        onClickLoginButton = onClickLoginButton,
                        onProviderClick = onProviderClick,
                    )

                    LoginLoadingOverlay(
                        visible = loginUiState is LoginUiState.Loading,
                        message = "正在登录…",
                    )
                }
            }
        }
    }
}

/**
 * 登录页主视图：顶部日落峡湾品牌头图 + HyperOS Miuix 卡片化表单（服务器地址、账号、密码与登录态）
 * 以及可选第三方单点登录入口与自托管搭建指南链接。
 */
@Composable
fun ContentViews(
    loginFormState: LoginFormState,
    onUserNameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onCheckedRememberSessionChange: (Boolean) -> Unit,
    onClickLoginButton: () -> Unit,
    onProviderClick: (SignInProvider) -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val uriHandler = LocalUriHandler.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.surface,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            // 横屏时限制头图高度不超过窗口 36%，为键盘上方的输入表单留出空间。
            val heroHeight = minOf(268.dp, maxHeight * 0.34f)
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(top = 12.dp, bottom = 28.dp),
            ) {
                FjordHero(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .fillMaxWidth()
                        .height(heroHeight),
                )

                Spacer(Modifier.height(16.dp))

                Card(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .fillMaxWidth(),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(18.dp),
                ) {
                    Text(
                        text = "登录服务器",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "登录到你自托管的 AdventureLog 服务器。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ServerUrlTextField(
                            serverUrl = loginFormState.serverUrl,
                            serverErrorState = loginFormState.urlError,
                            onValueChange = onServerUrlChange,
                            onClick = { },
                        )
                        if (shouldWarnPublicHttp(loginFormState.serverUrl)) {
                            Text(
                                text = UNENCRYPTED_CONNECTION,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        UserTextField(
                            user = loginFormState.userName,
                            userError = loginFormState.userNameError,
                            onUserChange = onUserNameChange,
                        )
                        PasswordTextField(
                            password = loginFormState.password,
                            passwordError = loginFormState.passwordError,
                            onPasswordChange = onPasswordChange,
                            onDone = onClickLoginButton,
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    RememberSessionSection(
                        checked = loginFormState.rememberSession,
                        onCheckedChange = onCheckedRememberSessionChange,
                    )
                    Spacer(Modifier.height(8.dp))
                    LoginButton(onClickLoginButton = onClickLoginButton)
                }

                if (loginFormState.providers.isNotEmpty()) {
                    ProviderSignInSection(
                        providers = loginFormState.providers,
                        onProviderClick = onProviderClick,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    text = "如何搭建服务器？",
                    onClick = { uriHandler.openUri("https://github.com/seanmorley15/AdventureLog") },
                    colors = ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        textColor = colors.primary,
                    ),
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                )
            }
        }
    }
}

/**
 * 服务器配置的第三方单点登录（OIDC / GitHub 等）入口区。
 */
@Composable
private fun ProviderSignInSection(
    providers: List<SignInProvider>,
    onProviderClick: (SignInProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = colors.dividerLine,
            )
            Text(
                text = "或",
                modifier = Modifier.padding(horizontal = 12.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = colors.dividerLine,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                providers.forEach { provider ->
                    Button(
                        onClick = { onProviderClick(provider) },
                        cornerRadius = 14.dp,
                        minHeight = 50.dp,
                        colors = ButtonDefaults.buttonColors(),
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("provider_sign_in_${provider.id}"),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Link,
                            contentDescription = null,
                            tint = colors.onSecondaryVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "使用 ${provider.name} 继续",
                            style = MiuixTheme.textStyles.button,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSecondaryVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 日落峡湾矢量插画头图，保留品牌视觉特征并融入 HyperOS 圆角与 Miuix 配色体系。
 */
@Composable
private fun FjordHero(modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val chipBackground = if (colors.surface.luminance() < 0.5f) {
        colors.surfaceContainer.copy(alpha = 0.92f)
    } else {
        colors.surfaceContainer.copy(alpha = 0.94f)
    }
    Box(modifier.clip(RoundedCornerShape(28.dp))) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .semantics { contentDescription = "日落时分的峡湾插画" },
        ) {
            val k = maxOf(size.width / 390f, size.height / 300f)
            val dx = (size.width - 390f * k) / 2f
            val dy = (size.height - 300f * k) / 2f
            fun p(x: Float, y: Float) = Offset(dx + x * k, dy + y * k)
            fun poly(vararg xy: Float) = Path().apply {
                moveTo(p(xy[0], xy[1]).x, p(xy[0], xy[1]).y)
                var i = 2
                while (i < xy.size) {
                    val o = p(xy[i], xy[i + 1])
                    lineTo(o.x, o.y)
                    i += 2
                }
                close()
            }
            drawRect(
                Brush.verticalGradient(
                    0f to Color(0xFF7F9BC4),
                    0.6f to Color(0xFFEDB59B),
                    1f to Color(0xFFF8D9B4),
                    startY = dy,
                    endY = dy + 300f * k,
                ),
            )
            drawCircle(Color(0xFFFFF3DE), radius = 18f * k, center = p(290f, 150f))
            drawPath(
                poly(
                    0f, 170f, 50f, 140f, 104f, 160f, 170f, 124f, 236f, 156f,
                    300f, 130f, 352f, 150f, 390f, 136f, 390f, 300f, 0f, 300f,
                ),
                Color(0xFFB49AA6).copy(alpha = 0.8f),
            )
            drawPath(
                poly(
                    0f, 200f, 70f, 168f, 140f, 192f, 214f, 160f, 282f, 188f,
                    340f, 172f, 390f, 182f, 390f, 300f, 0f, 300f,
                ),
                Color(0xFF7A7389),
            )
            drawRect(Color(0xFF3E5A72), topLeft = p(0f, 214f), size = Size(390f * k, 86f * k))
            drawPath(
                poly(
                    0f, 300f, 0f, 210f, 140f, 194f, 258f, 186f, 270f, 196f,
                    168f, 212f, 104f, 300f,
                ),
                Color(0xFF2F2A2A),
            )
            drawCircle(Color(0xFF141414), radius = 3f * k, center = p(250f, 176f))
        }

        // 底部渐变遮罩，保证白色与暖桃色标语清晰可读
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.32f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.58f),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .padding(16.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(chipBackground)
                .padding(start = 6.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LvjiBrandIcon(
                size = 26.dp,
                cornerRadius = 8.dp,
                contentDescription = null,
            )
            Text(
                text = "云旅迹",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceContainer,
            )
        }

        Text(
            text = buildAnnotatedString {
                append("你的旅程，\n尽在")
                withStyle(SpanStyle(color = Color(0xFFF8D9B4))) { append("你的服务器") }
            },
            style = MiuixTheme.textStyles.title1.copy(
                fontSize = 30.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
        )
    }
}

@Preview
@Composable
private fun LoginScreenLightPreview() {
    LoginScreen(
        loginUiState = LoginUiState.Empty,
        loginFormState = LoginFormState(
            userName = "traveler@example.com",
            password = "password123",
            serverUrl = "https://example-server.com",
            rememberSession = false,
        ),
        onNavigateToHome = {},
        onUserNameChange = {},
        onPasswordChange = {},
        onServerUrlChange = {},
        onCheckedRememberSessionChange = {},
        onClickLoginButton = {},
        clearErrors = {},
        themeMode = ThemeMode.LIGHT,
    )
}

@Preview
@Composable
private fun LoginScreenDarkPreview() {
    LoginScreen(
        loginUiState = LoginUiState.Empty,
        loginFormState = LoginFormState(
            userName = "traveler@example.com",
            password = "password123",
            serverUrl = "https://example-server.com",
            rememberSession = true,
        ),
        onNavigateToHome = {},
        onUserNameChange = {},
        onPasswordChange = {},
        onServerUrlChange = {},
        onCheckedRememberSessionChange = {},
        onClickLoginButton = {},
        clearErrors = {},
        themeMode = ThemeMode.DARK,
    )
}

@Preview
@Composable
private fun LoginScreenWithErrorsPreview() {
    LoginScreen(
        loginUiState = LoginUiState.Error("用户名或密码错误"),
        loginFormState = LoginFormState(
            userName = "invalid",
            password = "",
            serverUrl = "invalid-url",
            rememberSession = false,
            userNameError = true,
            passwordError = true,
            urlError = true,
        ),
        onNavigateToHome = {},
        onUserNameChange = {},
        onPasswordChange = {},
        onServerUrlChange = {},
        onCheckedRememberSessionChange = {},
        onClickLoginButton = {},
        clearErrors = {},
        themeMode = ThemeMode.LIGHT,
    )
}

@Preview
@Composable
private fun LoginScreenLoadingPreview() {
    LoginScreen(
        loginUiState = LoginUiState.Loading,
        loginFormState = LoginFormState(
            userName = "traveler@example.com",
            password = "password123",
            serverUrl = "https://example-server.com",
            rememberSession = false,
        ),
        onNavigateToHome = {},
        onUserNameChange = {},
        onPasswordChange = {},
        onServerUrlChange = {},
        onCheckedRememberSessionChange = {},
        onClickLoginButton = {},
        clearErrors = {},
        themeMode = ThemeMode.LIGHT,
    )
}
