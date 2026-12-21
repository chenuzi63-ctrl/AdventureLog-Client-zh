package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.domain.repository.LoginRepository
import com.desarrollodroide.adventurelog.core.model.LoginResult
import com.desarrollodroide.adventurelog.core.model.UserDetails

class LoginUseCase(
    private val loginRepository: LoginRepository
) {
    companion object {
        const val CANNOT_REACH_SERVER = "无法连接服务器，请检查服务器地址和网络连接。"
        const val NO_SESSION =
            "登录成功，但服务器未返回会话。当前地址可能指向 AdventureLog 网页前端而非 API，" +
                "请检查后端服务器地址和端口。"

        /**
         * A login can answer 200, name the user, and still carry no session: the AdventureLog web
         * app forwards the request to the API but strips set-cookie from what it forwards back.
         * Taken at face value that reads as success, so the app used to open Home and save the
         * credentials, and only there - once every request came back 401 - admit that nobody was
         * signed in. Without a session there is no session, whatever the status code says.
         */
        internal fun withSession(user: UserDetails): Either<String, UserDetails> =
            if (user.sessionToken.isNullOrBlank()) Either.Left(NO_SESSION) else Either.Right(user)
    }

    suspend operator fun invoke(url: String, username: String, password: String): Either<String, LoginResult> =
        when (val result = loginRepository.sendLogin(url, username, password)) {
            is Either.Left -> {
                when (result.value) {
                    // Not "Network unavailable": the phone's network is usually fine and it is the
                    // server that did not answer - a wrong address, a VPN that is off, a home
                    // server seen from outside. That is the thing to check (measured).
                    is ApiResponse.IOException -> Either.Left(CANNOT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("获取用户凭据失败，请稍后重试。")
                    ApiResponse.Forbidden -> Either.Left("用户名或密码错误")
                    ApiResponse.InvalidCredentials -> Either.Left("用户名或密码错误")
                }
            }

            is Either.Right -> when (val step = result.value) {
                is LoginResult.SignedIn -> when (val checked = withSession(step.user)) {
                    is Either.Left -> checked
                    is Either.Right -> Either.Right(step)
                }
                LoginResult.CodeRequired -> Either.Right(step)
            }
        }
}
