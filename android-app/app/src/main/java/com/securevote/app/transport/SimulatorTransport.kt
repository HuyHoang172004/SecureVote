package com.securevote.app.transport

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
private data class OpenSessionRequest(
    @SerialName("card_ref") val cardRef: String
)

@Serializable
private data class OpenSessionResponse(
    @SerialName("card_session_id") val cardSessionId: String
)

@Serializable
private data class TransmitApduRequest(
    @SerialName("command_hex") val commandHex: String
)

@Serializable
private data class TransmitApduResponse(
    @SerialName("response_hex") val responseHex: String
)

/**
 * Real Phase 1 transport communicating with Card Bridge HTTP API -> Java Card Simulator.
 */
class SimulatorTransport(
    baseUrl: String,
    private val client: OkHttpClient = defaultClient()
) : CardTransport {

    private val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override val transportLabel: String = "Simulator (Card Bridge)"
    override val isMock: Boolean = false

    override suspend fun checkHealth(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$normalizedBaseUrl/health")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw BridgeTransportException(
                        httpStatus = response.code,
                        message = "Bridge /health trả về HTTP ${response.code}: $body"
                    )
                }
                body.ifBlank { "HTTP ${response.code} OK" }
            }
        }
    }

    override suspend fun openSession(cardRef: String): String = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(OpenSessionRequest(cardRef = cardRef))
        val request = Request.Builder()
            .url("$normalizedBaseUrl/card-sessions")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        executeRequest(request, "POST /card-sessions") { body ->
            val parsed = json.decodeFromString<OpenSessionResponse>(body)
            if (parsed.cardSessionId.isBlank()) {
                throw BridgeTransportException(null, "Bridge trả về card_session_id rỗng")
            }
            parsed.cardSessionId
        }
    }

    override suspend fun transmit(sessionId: String, commandHex: String): ApduResponse =
        withContext(Dispatchers.IO) {
            val normalizedCmd = commandHex.trim().uppercase()
            if (!ApduProtocol.isValidHex(normalizedCmd)) {
                throw BridgeTransportException(null, "Command APDU hex không hợp lệ")
            }

            val payload = json.encodeToString(TransmitApduRequest(commandHex = normalizedCmd))
            val request = Request.Builder()
                .url("$normalizedBaseUrl/card-sessions/$sessionId/apdu")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            executeRequest(request, "POST /card-sessions/$sessionId/apdu") { body ->
                val parsed = json.decodeFromString<TransmitApduResponse>(body)
                ApduProtocol.parseResponse(parsed.responseHex)
            }
        }

    override suspend fun closeSession(sessionId: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$normalizedBaseUrl/card-sessions/$sessionId")
            .delete()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful && response.code != 404) {
                    throw BridgeTransportException(
                        httpStatus = response.code,
                        message = "Bridge DELETE /card-sessions/$sessionId lỗi HTTP ${response.code}"
                    )
                }
            }
        } catch (e: IOException) {
            throw BridgeTransportException(
                httpStatus = null,
                message = "Không thể đóng phiên Bridge ($sessionId): ${e.message}",
                cause = e
            )
        }
    }

    private fun <T> executeRequest(
        request: Request,
        operation: String,
        onSuccess: (String) -> T
    ): T {
        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = when (response.code) {
                        404 -> "Phiên thẻ không tồn tại (404)"
                        409 -> "Phiên thẻ đang bận (409)"
                        422 -> "Dữ liệu APDU/JSON không hợp lệ (422)"
                        else -> "Lỗi Bridge HTTP ${response.code}"
                    }
                    throw BridgeTransportException(
                        httpStatus = response.code,
                        message = "$operation: $hint${if (body.isNotBlank()) " — $body" else ""}"
                    )
                }
                onSuccess(body)
            }
        } catch (e: BridgeTransportException) {
            throw e
        } catch (e: IOException) {
            throw BridgeTransportException(
                httpStatus = null,
                message = "$operation lỗi kết nối/timeout tới Card Bridge: ${e.message}",
                cause = e
            )
        } catch (e: Exception) {
            throw BridgeTransportException(
                httpStatus = null,
                message = "$operation lỗi xử lý phản hồi Bridge: ${e.message}",
                cause = e
            )
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
