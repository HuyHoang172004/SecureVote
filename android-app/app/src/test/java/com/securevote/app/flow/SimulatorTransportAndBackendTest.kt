package com.securevote.app.flow

import com.securevote.app.network.BackendApiClient
import com.securevote.app.network.BackendApiException
import com.securevote.app.transport.ApduProtocol
import com.securevote.app.transport.ApduStatusException
import com.securevote.app.transport.BridgeTransportException
import com.securevote.app.transport.SimulatorTransport
import com.securevote.app.transport.mock.MockCardTransport
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SimulatorTransportAndBackendTest {

    private lateinit var bridgeServer: MockWebServer
    private lateinit var backendServer: MockWebServer

    @Before
    fun setUp() {
        bridgeServer = MockWebServer()
        backendServer = MockWebServer()
        bridgeServer.start()
        backendServer.start()
    }

    @After
    fun tearDown() {
        bridgeServer.shutdown()
        backendServer.shutdown()
    }

    @Test
    fun `end to end flow succeeds with SimulatorTransport and closes session`() = runTest {
        val challenge = "000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F"

        bridgeServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"card_session_id":"bridge-sess-1"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"response_hex":"9000"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"response_hex":"0100009000"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"response_hex":"01020304050607089000"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"response_hex":"${challenge}9000"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"closed":true}"""))

        backendServer.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"session_id":"550e8400-e29b-41d4-a716-446655440000","challenge_hex":"$challenge","status":"PENDING"}"""
            )
        )
        backendServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"session_id":"550e8400-e29b-41d4-a716-446655440000","status":"TRANSPORT_OK"}"""
            )
        )

        val transport = SimulatorTransport(bridgeServer.url("/").toString())
        val backend = BackendApiClient(backendServer.url("/").toString())
        val runner = FoundationTransportRunner(transport, backend)

        val result = runner.runEndToEnd("demo-card-01")

        assertFalse(result.isMock)
        assertEquals("TRANSPORT_OK", result.backendStatus)
        assertEquals("1.0.0", result.appletVersion)
        assertEquals("0102030405060708", result.cardIdHex)
        assertEquals(challenge, result.echoHex)
        assertEquals("9000", result.echoSw)

        // Verify all 6 Bridge requests including DELETE in finally
        assertEquals(6, bridgeServer.requestCount)
        assertEquals("POST /card-sessions", "${bridgeServer.takeRequest().let { "${it.method} ${it.path}" }}")
        repeat(4) {
            assertEquals("POST /card-sessions/bridge-sess-1/apdu", bridgeServer.takeRequest().let { "${it.method} ${it.path}" })
        }
        assertEquals("DELETE /card-sessions/bridge-sess-1", bridgeServer.takeRequest().let { "${it.method} ${it.path}" })
    }

    @Test
    fun `end to end flow closes bridge session even when applet returns error SW`() = runTest {
        bridgeServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"card_session_id":"bridge-sess-err"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"response_hex":"6A82"}"""))
        bridgeServer.enqueue(MockResponse().setResponseCode(200))

        val transport = SimulatorTransport(bridgeServer.url("/").toString())
        val backend = BackendApiClient(backendServer.url("/").toString())
        val runner = FoundationTransportRunner(transport, backend)

        var caught: ApduStatusException? = null
        try {
            runner.runEndToEnd("demo-card-01")
        } catch (e: ApduStatusException) {
            caught = e
        }

        assertEquals("6A82", caught?.sw)
        assertEquals(3, bridgeServer.requestCount)
        bridgeServer.takeRequest()
        bridgeServer.takeRequest()
        assertEquals("DELETE /card-sessions/bridge-sess-err", bridgeServer.takeRequest().let { "${it.method} ${it.path}" })
    }

    @Test
    fun `mock transport works with backend and marks isMock true`() = runTest {
        val challenge = "A0".repeat(32)
        backendServer.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"session_id":"sess-mock-1","challenge_hex":"$challenge","status":"PENDING"}"""
            )
        )
        backendServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"session_id":"sess-mock-1","status":"TRANSPORT_OK"}"""
            )
        )

        val runner = FoundationTransportRunner(
            cardTransport = MockCardTransport(),
            backendApiClient = BackendApiClient(backendServer.url("/").toString())
        )

        val result = runner.runEndToEnd("demo-card-01")
        assertTrue(result.isMock)
        assertEquals("TRANSPORT_OK", result.backendStatus)
        assertEquals(challenge, result.echoHex)
    }

    @Test
    fun `bridge 409 maps to BridgeTransportException with status 409`() = runTest {
        bridgeServer.enqueue(MockResponse().setResponseCode(409).setBody("session busy"))
        val transport = SimulatorTransport(bridgeServer.url("/").toString())

        var caught: BridgeTransportException? = null
        try {
            transport.openSession("demo-card-01")
        } catch (e: BridgeTransportException) {
            caught = e
        }
        assertEquals(409, caught?.httpStatus)
    }

    @Test
    fun `backend 422 maps to BackendApiException with status 422`() = runTest {
        backendServer.enqueue(MockResponse().setResponseCode(422).setBody("echo mismatch"))
        val backend = BackendApiClient(backendServer.url("/").toString())

        var caught: BackendApiException? = null
        try {
            backend.completeTransport("sess-1", "00".repeat(32), ApduProtocol.SW_OK)
        } catch (e: BackendApiException) {
            caught = e
        }
        assertEquals(422, caught?.httpStatus)
    }
}
