package com.desarrollodroide.adventurelog.feature.login

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.SignInProvider
import com.desarrollodroide.adventurelog.feature.login.model.LoginFormState
import com.desarrollodroide.adventurelog.feature.login.model.LoginUiState
import com.desarrollodroide.adventurelog.feature.login.ui.screen.LoginScreen
import org.junit.Assert.assertEquals
import org.junit.Test

/** Miuix 0.9.4 登录页核心表单、密码显隐与第三方登录入口测试。 */
@OptIn(ExperimentalTestApi::class)
class LoginScreenTest {

    private fun form(urlError: Boolean = false, passwordError: Boolean = false) = LoginFormState(
        userName = "claude",
        password = "secret",
        serverUrl = "https://example.test",
        rememberSession = false,
        userNameError = false,
        passwordError = passwordError,
        urlError = urlError,
    )

    @Test
    fun theFormIsLabelledAndSignsIn() = runComposeUiTest {
        var signIns = 0
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.Empty,
                loginFormState = form(),
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = { signIns++ },
                clearErrors = {},
            )
        }

        onNodeWithText("你的服务器", substring = true).assertIsDisplayed()
        onNodeWithText("服务器地址").assertIsDisplayed()
        onNodeWithText("用户名").assertIsDisplayed()
        onNodeWithText("密码").assertIsDisplayed()
        onNodeWithText("登录").performScrollTo().performClick()
        assertEquals(1, signIns)
        onNodeWithText("如何搭建服务器？").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun thePasswordCanBeShown() = runComposeUiTest {
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.Empty,
                loginFormState = form(),
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
            )
        }

        onNodeWithContentDescription("显示密码").performScrollTo().performClick()
        onNodeWithText("secret").assertIsDisplayed()
        onNodeWithContentDescription("隐藏密码").assertIsDisplayed()
    }

    @Test
    fun anErrorIsSaidUnderItsField() = runComposeUiTest {
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.Empty,
                loginFormState = form(urlError = true, passwordError = true),
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
            )
        }

        onNodeWithText("服务器地址格式无效").assertIsDisplayed()
        onNodeWithText("请输入密码").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aServersProvidersAreOfferedUnderThePassword() = runComposeUiTest {
        val chosen = mutableListOf<SignInProvider>()
        val github = SignInProvider("github", "GitHub")
        val authelia = SignInProvider("oidc/authelia", "Authelia")
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.Empty,
                loginFormState = form().copy(providers = listOf(github, authelia)),
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
                onProviderClick = { chosen += it },
            )
        }

        onNodeWithText("使用 GitHub 继续").performScrollTo().assertIsDisplayed()
        onNodeWithText("使用 Authelia 继续").performScrollTo().performClick()
        assertEquals(listOf(authelia), chosen)
    }

    @Test
    fun aServerWithoutProvidersOffersOnlyThePassword() = runComposeUiTest {
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.Empty,
                loginFormState = form(),
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
            )
        }

        onNodeWithText("使用 ", substring = true).assertDoesNotExist()
        onNodeWithText("或").assertDoesNotExist()
    }
}
