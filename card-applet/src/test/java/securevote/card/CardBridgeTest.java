package securevote.card;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static securevote.card.FoundationFixture.DATA;
import static securevote.card.FoundationFixture.command;
import static securevote.card.FoundationFixture.expected;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class CardBridgeTest {
    private static final String SESSIONS = "/card-sessions";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;

    @Before
    public void startBridge() throws IOException {
        server = CardBridge.start(new InetSocketAddress("127.0.0.1", 0));
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    }

    @After
    public void stopBridge() {
        if (server != null) {
            server.stop(0);
        }
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void forwardsAppletResponsesAndStatusWords() throws Exception {
        success(request("GET", "/health", null));
        String apdu = openSession() + "/apdu";

        JsonObject vectors = DATA.getAsJsonObject("negative");
        String wrongAid = vectors.getAsJsonObject("bad_aid").get("command").getAsString();
        assertTrue(!transmit(apdu, wrongAid).endsWith("9000"));
        assertTrue(transmit(apdu, command("select")).endsWith("9000"));
        assertEquals(expected("version_response"), transmit(apdu, command("version")));
        assertEquals(expected("example_card_id_response"), transmit(apdu, command("card_id")));
        assertEquals(expected("echo_response"), transmit(apdu, command("echo")));

        JsonObject wrongLength = vectors.getAsJsonObject("bad_echo_length");
        assertEquals(wrongLength.get("sw").getAsString(), transmit(apdu, wrongLength.get("command").getAsString()));
    }

    @Test
    public void closesTheOnlyActiveSessionAndResetsSelection() throws Exception {
        String first = openSession();
        assertTrue(transmit(first + "/apdu", command("select")).endsWith("9000"));
        assertEquals(409, openSessionRequest().statusCode());

        success(request("DELETE", first, null));
        assertEquals(404, request("DELETE", first, null).statusCode());
        assertEquals(404, apduRequest(first + "/apdu", command("version")).statusCode());

        String second = openSession();
        assertNotEquals(first, second);
        assertTrue(!transmit(second + "/apdu", command("version")).endsWith("9000"));
        assertTrue(transmit(second + "/apdu", command("select")).endsWith("9000"));
        assertEquals(expected("version_response"), transmit(second + "/apdu", command("version")));
        success(request("DELETE", second, null));
    }

    @Test
    public void simultaneousOpensAllowExactlyOneSession() throws Exception {
        HttpRequest open = openRequest();
        var pendingFirst = client.sendAsync(open, HttpResponse.BodyHandlers.ofString());
        var pendingSecond = client.sendAsync(open, HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> first = pendingFirst.get(10, TimeUnit.SECONDS);
        HttpResponse<String> second = pendingSecond.get(10, TimeUnit.SECONDS);

        assertEquals(2, Math.min(first.statusCode(), second.statusCode()) / 100);
        assertEquals(409, Math.max(first.statusCode(), second.statusCode()));
        HttpResponse<String> opened = first.statusCode() == 409 ? second : first;
        success(request("DELETE", SESSIONS + "/" + field(opened, "card_session_id"), null));
    }

    @Test
    public void rejectsMalformedApduAndJsonWithTransportStatus() throws Exception {
        String apdu = openSession() + "/apdu";

        for (String malformed : new String[] {"NOT_HEX", "8010000", "801000", "8071000020AB20"}) {
            assertEquals(malformed, 422, apduRequest(apdu, malformed).statusCode());
        }
        assertEquals(422, request("POST", apdu, "{}").statusCode());
        assertEquals(422, request("POST", apdu, "{invalid JSON}").statusCode());
    }

    private HttpRequest openRequest() {
        return buildRequest("POST", SESSIONS, json("card_ref", DATA.get("card_ref").getAsString()));
    }

    private HttpResponse<String> openSessionRequest() throws IOException, InterruptedException {
        return client.send(openRequest(), HttpResponse.BodyHandlers.ofString());
    }

    private String openSession() throws IOException, InterruptedException {
        HttpResponse<String> response = openSessionRequest();
        success(response);
        String id = field(response, "card_session_id");
        UUID.fromString(id);
        return SESSIONS + "/" + id;
    }

    private HttpResponse<String> apduRequest(String path, String commandHex) throws IOException, InterruptedException {
        return request("POST", path, json("command_hex", commandHex));
    }

    private String transmit(String path, String commandHex) throws IOException, InterruptedException {
        HttpResponse<String> response = apduRequest(path, commandHex);
        success(response);
        return field(response, "response_hex");
    }

    private HttpResponse<String> request(String method, String path, String body) throws IOException, InterruptedException {
        return client.send(buildRequest(method, path, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest buildRequest(String method, String path, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT);
        HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
        if (body != null) {
            builder.header("Content-Type", "application/json");
            publisher = HttpRequest.BodyPublishers.ofString(body);
        }
        return builder.method(method, publisher).build();
    }

    private static void success(HttpResponse<String> response) {
        assertEquals(response.toString(), 2, response.statusCode() / 100);
    }

    private static String field(HttpResponse<String> response, String name) {
        return JsonParser.parseString(response.body()).getAsJsonObject().get(name).getAsString();
    }

    private static String json(String name, String value) {
        JsonObject object = new JsonObject();
        object.addProperty(name, value);
        return object.toString();
    }
}
