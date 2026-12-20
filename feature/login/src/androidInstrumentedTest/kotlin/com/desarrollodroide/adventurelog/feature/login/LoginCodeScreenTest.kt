package com.desarrollodroide.adventurelog.feature.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.domain.usecase.VerifyLoginCodeUseCase
import com.desarrollodroide.adventurelog.feature.login.model.LoginFormState
import com.desarrollodroide.adventurelog.feature.login.model.LoginUiState
import com.desarrollodroide.adventurelog.feature.login.ui.screen.LoginScreen
import org.junit.Assert.assertEquals
import org.junit.Test

/** 两步验证页交互与中文错误文案本地化测试。 */
@OptIn(ExperimentalTestApi::class)
class LoginCodeScreenTest {

    private val form = LoginFormState(
        userName = "claude",
        password = "secret",
        serverUrl = "https://qa.test",
    )

    @Test
    fun theCodeIsTypedAndVerified() = runComposeUiTest {
        var state by mutableStateOf(LoginUiState.CodeRequired())
        var verified = 0
        setContent {
            LoginScreen(
                loginUiState = state,
                loginFormState = form,
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
                onLoginCodeChange = { state = state.copy(code = it) },
                onVerifyLoginCode = { verified++ },
                onCancelLoginCode = {},
            )
        }

        onNodeWithText("最后一步", substring = true).assertIsDisplayed()
        onNodeWithText("验证器应用", substring = true).assertIsDisplayed()
        onNode(hasSetTextAction()).assertIsFocused()
        onNode(hasSetTextAction()).performTextInput("123456")
        assertEquals("123456", state.code)
        onNodeWithText("验证").performScrollTo().performClick()
        assertEquals(1, verified)
        onNodeWithText("恢复码", substring = true).assertIsDisplayed()
    }

    @Test
    fun aWrongCodeIsSaidUnderTheFieldInChinese() = runComposeUiTest {
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.CodeRequired(error = VerifyLoginCodeUseCase.INCORRECT_CODE),
                loginFormState = form,
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
            )
        }

        onNodeWithText("验证码不正确", substring = true).assertIsDisplayed()
    }

    @Test
    fun theWayBackGoesToThePassword() = runComposeUiTest {
        var cancelled = 0
        setContent {
            LoginScreen(
                loginUiState = LoginUiState.CodeRequired(),
                loginFormState = form,
                onNavigateToHome = {},
                onUserNameChange = {},
                onPasswordChange = {},
                onServerUrlChange = {},
                onCheckedRememberSessionChange = {},
                onClickLoginButton = {},
                clearErrors = {},
                onCancelLoginCode = { cancelled++ },
            )
        }

        onNodeWithContentDescription("返回登录").performClick()
        onNodeWithText("返回登录").performScrollTo().performClick()
        assertEquals(2, cancelled)
    }
}
