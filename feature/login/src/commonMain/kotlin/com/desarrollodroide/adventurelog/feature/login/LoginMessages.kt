package com.desarrollodroide.adventurelog.feature.login

import com.desarrollodroide.adventurelog.core.domain.usecase.LoginUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ProviderSignInUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.VerifyLoginCodeUseCase

/**
 * 将底层用例或网络层返回的英文登录/验证提示兜底转换为自然简体中文，保证界面 100% 简体中文。
 */
fun localizeLoginMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return when {
        text == LoginUseCase.CANNOT_REACH_SERVER ->
            "无法连接服务器，请检查服务器地址和网络连接。"
        text == LoginUseCase.NO_SESSION ->
            "已通过验证，但服务器未返回登录会话。这通常是因为填写了网页端地址而非后端 API 地址，请检查服务器地址与端口。"
        text == "Invalid username or password" ->
            "用户名或密码错误，请重新输入。"
        text == "Error getting user credentials, try again later" ->
            "获取账号凭据失败，请稍后重试。"
        text == VerifyLoginCodeUseCase.ENTER_A_CODE ->
            "请输入验证器应用中的 6 位验证码，或 8 位恢复码。"
        text == VerifyLoginCodeUseCase.INCORRECT_CODE ->
            "验证码不正确。动态验证码每 30 秒刷新一次，请输入当前验证码。"
        text == VerifyLoginCodeUseCase.EXPIRED ->
            "登录验证已超时，请返回重新登录。"
        text == VerifyLoginCodeUseCase.TOO_MANY_ATTEMPTS ||
            text == ProviderSignInUseCase.TOO_MANY_ATTEMPTS ->
            "尝试次数过多，请等待一分钟后再试。"
        text == VerifyLoginCodeUseCase.FAILED ->
            "校验验证码失败，请稍后重试。"
        text == ProviderSignInUseCase.CANCELLED ->
            "已在浏览器中取消登录。"
        text == ProviderSignInUseCase.NOT_WAITING ->
            "当前登录请求已失效，请重新发起登录。"
        text == ProviderSignInUseCase.OTHER_SIGN_IN ->
            "浏览器返回了另一次登录的结果，请重新发起登录。"
        text == ProviderSignInUseCase.CODE_REJECTED ->
            "登录回调已过期或已被使用，请重新发起登录。"
        text == ProviderSignInUseCase.FAILED ->
            "未能完成第三方登录，请稍后重试。"
        text.startsWith(ProviderSignInUseCase.SERVER_REFUSED) -> {
            val detail = text.removePrefix(ProviderSignInUseCase.SERVER_REFUSED).trim()
            if (detail.isEmpty()) "服务器拒绝了此次登录，请稍后重试。" else "服务器拒绝了此次登录：$detail"
        }
        text == "There's no browser on this phone to sign in with." ->
            "当前设备未找到可用浏览器，无法进行第三方登录。"
        text.startsWith("Unexpected error occurred:") -> {
            val detail = text.removePrefix("Unexpected error occurred:").trim()
            if (detail.isEmpty() || detail == "null") "登录时发生未知错误，请稍后重试。" else "登录时发生未知错误：$detail"
        }
        else -> text
    }
}
