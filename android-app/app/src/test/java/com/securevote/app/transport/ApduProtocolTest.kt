package com.securevote.app.transport

import com.securevote.app.transport.mock.MockCardTransport
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApduProtocolTest {

    @Test
    fun `echo command and response match apdu_vectors fixture`() {
        val challenge = "000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F"
        val expectedCmd = "8071000020000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F20"
        val expectedRespHex = "000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F9000"

        assertEquals(expectedCmd, ApduProtocol.buildEchoCommandHex(challenge))

        val parsed = ApduProtocol.parseResponse(expectedRespHex)
        assertTrue(parsed.isSuccess)
        assertEquals("9000", parsed.sw)
        assertEquals(challenge, parsed.dataHex)
    }

    @Test
    fun `formatVersion parses 010000 to 1_0_0`() {
        val parsed = ApduProtocol.parseResponse("0100009000")
        assertTrue(parsed.isSuccess)
        assertEquals("1.0.0", ApduProtocol.formatVersion(parsed.dataHex))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `buildEchoCommandHex rejects 31 byte challenge`() {
        ApduProtocol.buildEchoCommandHex("00".repeat(31))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseResponse rejects non hex string`() {
        ApduProtocol.parseResponse("ZZZZ")
    }

    @Test
    fun `mock card transport enforces spec and negative SW cases`() = runTest {
        val mock = MockCardTransport()
        assertTrue(mock.isMock)

        val sessionId = mock.openSession("demo-card-01")

        // Wrong AID -> 6A82
        val badSelect = mock.transmit(sessionId, "00A4040006F053560100FF00")
        assertFalse(badSelect.isSuccess)
        assertEquals("6A82", badSelect.sw)

        // Correct SELECT -> 9000
        val okSelect = mock.transmit(sessionId, ApduProtocol.SELECT_COMMAND_HEX)
        assertTrue(okSelect.isSuccess)

        // Bad CLA -> 6E00
        assertEquals("6E00", mock.transmit(sessionId, "9010000000").sw)
        // Bad INS -> 6D00
        assertEquals("6D00", mock.transmit(sessionId, "807F000000").sw)
        // Bad P1/P2 -> 6A86
        assertEquals("6A86", mock.transmit(sessionId, "8010010000").sw)
        // Bad ECHO length -> 6700
        assertEquals("6700", mock.transmit(sessionId, "807100001F" + "00".repeat(31) + "20").sw)

        mock.closeSession(sessionId)
    }
}
