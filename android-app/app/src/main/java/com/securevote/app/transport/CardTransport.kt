package com.securevote.app.transport

/**
 * Abstraction for communicating with a smart card / simulated Java Card applet.
 * Phase 1 uses [SimulatorTransport] (via Card Bridge) or isolated [com.securevote.app.transport.mock.MockCardTransport].
 */
interface CardTransport {
    val transportLabel: String
    val isMock: Boolean

    suspend fun checkHealth(): Result<String>
    suspend fun openSession(cardRef: String): String
    suspend fun transmit(sessionId: String, commandHex: String): ApduResponse
    suspend fun closeSession(sessionId: String)
}
