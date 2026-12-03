package com.securevote.app.flow

import com.securevote.app.network.BackendApiClient
import com.securevote.app.transport.ApduProtocol
import com.securevote.app.transport.ApduStatusException
import com.securevote.app.transport.CardTransport

data class TransportRunResult(
    val isMock: Boolean,
    val cardSessionId: String,
    val appletVersion: String,
    val versionHex: String,
    val cardIdHex: String,
    val backendSessionId: String,
    val challengeHex: String,
    val echoHex: String,
    val echoSw: String,
    val backendStatus: String,
    val logs: List<String>
)

/**
 * Orchestrates the Phase 1 Foundation end-to-end transport flow:
 * Bridge openSession -> SELECT -> GET_VERSION -> GET_DEMO_CARD_ID ->
 * Backend /start -> ECHO_DEMO -> Backend /complete -> finally closeSession.
 */
class FoundationTransportRunner(
    private val cardTransport: CardTransport,
    private val backendApiClient: BackendApiClient
) {
    suspend fun runEndToEnd(
        cardRef: String,
        onLog: (String) -> Unit = {}
    ): TransportRunResult {
        val logs = mutableListOf<String>()
        fun log(msg: String) {
            logs.add(msg)
            onLog(msg)
        }

        log("Chế độ transport: ${cardTransport.transportLabel}")
        var cardSessionId: String? = null

        try {
            log("1. Mở phiên thẻ ảo (card_ref=$cardRef)...")
            val sessionId = cardTransport.openSession(cardRef)
            cardSessionId = sessionId
            log("   card_session_id = $sessionId")

            log("2. Gửi SELECT AID (${ApduProtocol.DEMO_AID_HEX})...")
            val selectResp = cardTransport.transmit(sessionId, ApduProtocol.SELECT_COMMAND_HEX)
            if (!selectResp.isSuccess) {
                throw ApduStatusException("SELECT", selectResp.sw)
            }
            log("   SELECT SW=${selectResp.sw}")

            log("3. Gửi GET_VERSION...")
            val versionResp = cardTransport.transmit(sessionId, ApduProtocol.GET_VERSION_COMMAND_HEX)
            if (!versionResp.isSuccess) {
                throw ApduStatusException("GET_VERSION", versionResp.sw)
            }
            val appletVersion = ApduProtocol.formatVersion(versionResp.dataHex)
            log("   Version = $appletVersion (hex=${versionResp.dataHex}, SW=${versionResp.sw})")

            log("4. Gửi GET_DEMO_CARD_ID...")
            val idResp = cardTransport.transmit(sessionId, ApduProtocol.GET_DEMO_CARD_ID_COMMAND_HEX)
            if (!idResp.isSuccess) {
                throw ApduStatusException("GET_DEMO_CARD_ID", idResp.sw)
            }
            require(ApduProtocol.isValidHex(idResp.dataHex, ApduProtocol.CARD_ID_BYTE_LENGTH)) {
                "GET_DEMO_CARD_ID trả về độ dài không hợp lệ: ${idResp.dataHex}"
            }
            val cardIdHex = idResp.dataHex
            log("   Demo Card ID = $cardIdHex (SW=${idResp.sw})")

            log("5. Gọi Backend POST /api/v1/dev/transport/start...")
            val startResp = backendApiClient.startTransport(
                cardIdHex = cardIdHex,
                appletVersion = appletVersion
            )
            log("   backend session_id = ${startResp.sessionId}")
            log("   challenge_hex = ${startResp.challengeHex}")

            log("6. Gửi ECHO_DEMO tới Applet...")
            val echoCmd = ApduProtocol.buildEchoCommandHex(startResp.challengeHex)
            val echoResp = cardTransport.transmit(sessionId, echoCmd)
            if (!echoResp.isSuccess) {
                throw ApduStatusException("ECHO_DEMO", echoResp.sw)
            }
            require(ApduProtocol.isValidHex(echoResp.dataHex, ApduProtocol.CHALLENGE_BYTE_LENGTH)) {
                "ECHO_DEMO trả về độ dài không hợp lệ: ${echoResp.dataHex.length / 2} bytes"
            }
            log("   echo_hex = ${echoResp.dataHex} (SW=${echoResp.sw})")

            log("7. Gọi Backend POST /api/v1/dev/transport/complete...")
            val completeResp = backendApiClient.completeTransport(
                sessionId = startResp.sessionId,
                echoHex = echoResp.dataHex,
                sw = echoResp.sw
            )
            log("   Backend status = ${completeResp.status}")

            return TransportRunResult(
                isMock = cardTransport.isMock,
                cardSessionId = sessionId,
                appletVersion = appletVersion,
                versionHex = versionResp.dataHex,
                cardIdHex = cardIdHex,
                backendSessionId = completeResp.sessionId,
                challengeHex = startResp.challengeHex,
                echoHex = echoResp.dataHex,
                echoSw = echoResp.sw,
                backendStatus = completeResp.status,
                logs = logs.toList()
            )
        } finally {
            if (cardSessionId != null) {
                try {
                    log("8. Đóng phiên thẻ ảo ($cardSessionId)...")
                    cardTransport.closeSession(cardSessionId)
                    log("   Đã đóng phiên thẻ.")
                } catch (closeErr: Throwable) {
                    log("   Cảnh báo khi đóng phiên: ${closeErr.message}")
                }
            }
        }
    }
}
