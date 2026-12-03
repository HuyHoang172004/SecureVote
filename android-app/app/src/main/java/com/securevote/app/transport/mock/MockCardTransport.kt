package com.securevote.app.transport.mock

import com.securevote.app.transport.ApduProtocol
import com.securevote.app.transport.ApduResponse
import com.securevote.app.transport.BridgeTransportException
import com.securevote.app.transport.CardTransport
import java.util.UUID

/**
 * Isolated local mock transport for independent Android development before Card Bridge is ready.
 * MUST NOT be reported as real Java Card Simulator integration.
 */
class MockCardTransport(
    private val demoCardIdHex: String = "0102030405060708",
    private val versionHex: String = "010000"
) : CardTransport {

    override val transportLabel: String = "MOCK LOCAL (Chưa qua Simulator)"
    override val isMock: Boolean = true

    private val activeSessions = mutableMapOf<String, Boolean>()

    override suspend fun checkHealth(): Result<String> =
        Result.success("MOCK_READY (local in-memory, not Simulator)")

    override suspend fun openSession(cardRef: String): String {
        val id = "mock-${UUID.randomUUID()}"
        activeSessions[id] = false
        return id
    }

    override suspend fun transmit(sessionId: String, commandHex: String): ApduResponse {
        val isSelected = activeSessions[sessionId]
            ?: throw BridgeTransportException(404, "Mock session không tồn tại: $sessionId")

        val cmd = commandHex.trim().uppercase()
        if (!ApduProtocol.isValidHex(cmd) || cmd.length < 10) {
            throw BridgeTransportException(422, "Mock: APDU hex không hợp lệ")
        }

        // SELECT
        if (cmd.startsWith("00A40400")) {
            val lc = cmd.substring(8, 10).toInt(16)
            val expectedMinLen = 10 + lc * 2
            if (cmd.length < expectedMinLen) {
                return ApduResponse("", "6700")
            }
            val aid = cmd.substring(10, 10 + lc * 2)
            return if (aid == ApduProtocol.DEMO_AID_HEX) {
                activeSessions[sessionId] = true
                ApduResponse("", ApduProtocol.SW_OK)
            } else {
                activeSessions[sessionId] = false
                ApduResponse("", "6A82")
            }
        }

        if (!isSelected) {
            return ApduResponse("", "6985")
        }

        val cla = cmd.substring(0, 2)
        val ins = cmd.substring(2, 4)
        val p1p2 = cmd.substring(4, 8)

        if (cla != ApduProtocol.CLA_PROPRIETARY) {
            return ApduResponse("", "6E00")
        }
        if (p1p2 != "0000") {
            return ApduResponse("", "6A86")
        }

        return when (ins) {
            "10" -> {
                if (cmd != ApduProtocol.GET_VERSION_COMMAND_HEX) {
                    ApduResponse("", "6700")
                } else {
                    ApduResponse(versionHex, ApduProtocol.SW_OK)
                }
            }
            "70" -> {
                if (cmd != ApduProtocol.GET_DEMO_CARD_ID_COMMAND_HEX) {
                    ApduResponse("", "6700")
                } else {
                    ApduResponse(demoCardIdHex, ApduProtocol.SW_OK)
                }
            }
            "71" -> {
                val lc = cmd.substring(8, 10).toInt(16)
                val expectedTotalChars = 10 + lc * 2 + 2 // header(5B) + data(Lc) + Le(1B)
                if (lc != ApduProtocol.CHALLENGE_BYTE_LENGTH || cmd.length != expectedTotalChars) {
                    return ApduResponse("", "6700")
                }
                val le = cmd.substring(cmd.length - 2).toInt(16)
                if (le != ApduProtocol.CHALLENGE_BYTE_LENGTH) {
                    return ApduResponse("", "6700")
                }
                val data = cmd.substring(10, 10 + lc * 2)
                ApduResponse(data, ApduProtocol.SW_OK)
            }
            else -> ApduResponse("", "6D00")
        }
    }

    override suspend fun closeSession(sessionId: String) {
        activeSessions.remove(sessionId)
    }
}
