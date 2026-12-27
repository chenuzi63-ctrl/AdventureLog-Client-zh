package com.desarrollodroide.adventurelog.core.data.local

import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Outcome of probing a user-supplied Amap WebService Key against a lightweight Amap endpoint.
 */
data class AmapKeyValidationResult(
    val isValid: Boolean,
    val errorCode: String? = null,
    val errorMessage: String? = null,
)

interface AmapKeyStore {
    fun read(): String?
    fun write(value: String?)
}

class LocalAmapConfigRepository(
    private val store: AmapKeyStore,
    private val httpClient: HttpClient,
    private val ioDispatcher: CoroutineDispatcher,
    private val json: Json = DefaultWeatherGeocodingJson,
) {
    private val configured = MutableStateFlow(!store.read().isNullOrBlank())

    fun migrateLegacyKey(database: AdventureLogLocalDatabase) {
        val queries = database.localMetaQueries
        val legacy = queries.selectByKey(AMAP_WEB_SERVICE_KEY).executeAsOneOrNull() ?: return
        if (store.read() == null && legacy.isNotBlank()) store.write(legacy.trim())
        queries.deleteByKey(AMAP_WEB_SERVICE_KEY)
        configured.value = !store.read().isNullOrBlank()
    }

    suspend fun getKey() = withContext(ioDispatcher) { store.read() }

    suspend fun saveKey(key: String) = withContext(ioDispatcher) {
        val value = key.trim().takeIf { it.isNotEmpty() }
        store.write(value)
        configured.value = value != null
    }

    suspend fun clearKey() = saveKey("")

    fun observeHasKey(): Flow<Boolean> = configured

    /**
     * Sends a lightweight district lookup request to verify whether [key] is accepted by Amap
     * WebService API, returning a clear diagnostic reason on failure.
     */
    suspend fun testKeyValidity(key: String): AmapKeyValidationResult = withContext(ioDispatcher) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            return@withContext AmapKeyValidationResult(
                isValid = false,
                errorCode = "EMPTY_KEY",
                errorMessage = "高德 WebService Key 不能为空",
            )
        }
        try {
            val response = httpClient.get(AMAP_DISTRICT_PROBE_URL) {
                parameter("keywords", "100000")
                parameter("subdistrict", "0")
                parameter("key", trimmed)
            }
            if (!response.status.isSuccess()) {
                return@withContext AmapKeyValidationResult(
                    isValid = false,
                    errorCode = "HTTP_${response.status.value}",
                    errorMessage = "高德服务暂不可用",
                )
            }
            val body = json.parseToJsonElement(response.bodyAsText()).jsonObject
            val status = body["status"]?.jsonPrimitive?.contentOrNull
            val infoCode = body["infocode"]?.jsonPrimitive?.contentOrNull
            val info = body["info"]?.jsonPrimitive?.contentOrNull
            if (status == "1" && (infoCode == null || infoCode == "10000")) {
                AmapKeyValidationResult(isValid = true)
            } else {
                AmapKeyValidationResult(
                    isValid = false,
                    errorCode = infoCode?.takeIf { it.matches(Regex("[0-9]{5}")) } ?: "AMAP_ERROR",
                    errorMessage = mapAmapErrorReason(infoCode, info),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AmapKeyValidationResult(
                isValid = false,
                errorCode = "NETWORK_ERROR",
                errorMessage = "网络请求失败，请检查网络连接",
            )
        }
    }

    companion object {
        const val AMAP_WEB_SERVICE_KEY: String = "amap_web_service_key"
        internal const val AMAP_DISTRICT_PROBE_URL: String = "https://restapi.amap.com/v3/config/district"
    }
}

internal val DefaultWeatherGeocodingJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

internal fun mapAmapErrorReason(infoCode: String?, rawInfo: String?): String = when (infoCode) {
    "10001" -> "Key 不正确或已过期（10001）"
    "10002" -> "没有权限使用相应服务（10002）"
    "10003" -> "访问已超出日访问量限制（10003）"
    "10004" -> "单位时间访问过于频繁（10004）"
    "10005" -> "IP 白名单出错，发送请求的服务器 IP 不在白名单内（10005）"
    "10009" -> "请求 Key 与绑定平台不符，请确认使用的是 Web服务 Key（10009）"
    "10010" -> "IP 访问超限（10010）"
    "10012" -> "权限不足，服务请求被拒绝（10012）"
    "10013" -> "Key 被删除（10013）"
    "10014" -> "云图服务 QPS 超限（10014）"
    "10019", "10020", "10021" -> "并发或 QPS 超出限制（$infoCode）"
    else -> "高德接口校验失败"
}
