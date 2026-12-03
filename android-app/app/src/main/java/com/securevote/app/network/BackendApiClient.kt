package com.securevote.app.network

import com.securevote.app.transport.ApduProtocol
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
data class TransportStartRequest(
    @SerialName("card_id_hex") val cardIdHex: String,
    @SerialName("applet_version") val appletVersion: String
)

@Serializable
data class TransportStartResponse(
    @SerialName("session_id") val sessionId: String,
    @SerialName("challenge_hex") val challengeHex: String,
    val status: String
)

@Serializable
data class TransportCompleteRequest(
    @SerialName("session_id") val sessionId: String,
    @SerialName("echo_hex") val echoHex: String,
    val sw: String
)

@Serializable
data class TransportCompleteResponse(
    @SerialName("session_id") val sessionId: String,
    val status: String
)

@Serializable
data class SampleCandidate(
    val id: String = "",
    val name: String = ""
)

@Serializable
data class SampleElection(
    val id: String = "",
    val title: String = "",
    val candidates: List<SampleCandidate> = emptyList()
)

class BackendApiException(
    val httpStatus: Int?,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * REST client for SecureVote Backend DEV/DEMO endpoints (Phase 1).
 */
class BackendApiClient(
    baseUrl: String,
    private val client: OkHttpClient = defaultClient()
) {
    private val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun checkHealth(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$normalizedBaseUrl/health")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw BackendApiException(
                        httpStatus = response.code,
                        message = "Backend /health trả về HTTP ${response.code}: $body"
                    )
                }
                body.ifBlank { "HTTP ${response.code} OK" }
            }
        }
    }

    suspend fun startTransport(
        cardIdHex: String,
        appletVersion: String
    ): TransportStartResponse = withContext(Dispatchers.IO) {
        val normalizedCardId = cardIdHex.trim().uppercase()
        require(ApduProtocol.isValidHex(normalizedCardId, ApduProtocol.CARD_ID_BYTE_LENGTH)) {
            "card_id_hex phải gồm 8 byte (16 ký tự hex viết hoa)"
        }

        val payload = json.encodeToString(
            TransportStartRequest(
                cardIdHex = normalizedCardId,
                appletVersion = appletVersion.trim()
            )
        )
        val request = Request.Builder()
            .url("$normalizedBaseUrl/api/v1/dev/transport/start")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        executeRequest(request, "POST /api/v1/dev/transport/start", expectedStatus = 201) { body ->
            val parsed = json.decodeFromString<TransportStartResponse>(body)
            val challenge = parsed.challengeHex.trim().uppercase()
            if (parsed.sessionId.isBlank() ||
                !ApduProtocol.isValidHex(challenge, ApduProtocol.CHALLENGE_BYTE_LENGTH)
            ) {
                throw BackendApiException(null, "Backend trả về session_id hoặc challenge_hex không hợp lệ")
            }
            parsed.copy(challengeHex = challenge)
        }
    }

    suspend fun completeTransport(
        sessionId: String,
        echoHex: String,
        sw: String
    ): TransportCompleteResponse = withContext(Dispatchers.IO) {
        val normalizedEcho = echoHex.trim().uppercase()
        val normalizedSw = sw.trim().uppercase()
        require(ApduProtocol.isValidHex(normalizedEcho, ApduProtocol.CHALLENGE_BYTE_LENGTH)) {
            "echo_hex phải gồm 32 byte (64 ký tự hex viết hoa)"
        }
        require(ApduProtocol.isValidHex(normalizedSw, 2)) {
            "sw phải gồm 2 byte (4 ký tự hex viết hoa)"
        }

        val payload = json.encodeToString(
            TransportCompleteRequest(
                sessionId = sessionId.trim(),
                echoHex = normalizedEcho,
                sw = normalizedSw
            )
        )
        val request = Request.Builder()
            .url("$normalizedBaseUrl/api/v1/dev/transport/complete")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        executeRequest(request, "POST /api/v1/dev/transport/complete", expectedStatus = 200) { body ->
            val parsed = json.decodeFromString<TransportCompleteResponse>(body)
            if (parsed.status.isBlank()) {
                throw BackendApiException(null, "Backend trả về status rỗng")
            }
            parsed
        }
    }

    suspend fun getSampleElections(): Result<List<SampleElection>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$normalizedBaseUrl/api/v1/dev/elections")
                .get()
                .build()
            executeRequest(request, "GET /api/v1/dev/elections", expectedStatus = null) { body ->
                json.decodeFromString<List<SampleElection>>(body)
            }
        }
    }

    private fun <T> executeRequest(
        request: Request,
        operation: String,
        expectedStatus: Int?,
        onSuccess: (String) -> T
    ): T {
        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val statusOk = if (expectedStatus != null) {
                    response.code == expectedStatus
                } else {
                    response.isSuccessful
                }
                if (!statusOk) {
                    val hint = when (response.code) {
                        404 -> "Session không tồn tại (404)"
                        409 -> "Session đã hoàn thành trước đó (409)"
                        422 -> "Dữ liệu/echo/SW không hợp lệ (422)"
                        else -> "Lỗi Backend HTTP ${response.code}"
                    }
                    throw BackendApiException(
                        httpStatus = response.code,
                        message = "$operation: $hint${if (body.isNotBlank()) " — $body" else ""}"
                    )
                }
                onSuccess(body)
            }
        } catch (e: BackendApiException) {
            throw e
        } catch (e: IOException) {
            throw BackendApiException(
                httpStatus = null,
                message = "$operation lỗi kết nối/timeout tới Backend: ${e.message}",
                cause = e
            )
        } catch (e: Exception) {
            throw BackendApiException(
                httpStatus = null,
                message = "$operation lỗi xử lý phản hồi Backend: ${e.message}",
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
