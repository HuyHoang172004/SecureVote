package securevote.card;

import com.google.gson.Gson;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.base.SimulatorRuntime;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import javacard.framework.AID;

import java.io.IOException;
import java.io.StringReader;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CardBridge {
    private static final System.Logger LOGGER = System.getLogger(CardBridge.class.getName());
    private static final Gson GSON = new Gson();
    private static final HexFormat HEX = HexFormat.of().withUpperCase();
    private static final Pattern UPPERCASE_HEX = Pattern.compile("[0-9A-F]+");
    private static final Pattern SESSION_PATH = Pattern.compile("/card-sessions/([^/]+)(/apdu)?");
    private static final int MAX_BODY_BYTES = 4096;
    private static final int MAX_SHORT_APDU_BYTES = 261;

    private final Simulator simulator = new Simulator(new SimulatorRuntime());
    private String activeSession;

    private CardBridge() {
        byte[] aid = HEX.parseHex("F05356010002");
        simulator.installApplet(new AID(aid, (short) 0, (byte) aid.length), SecureVoteApplet.class);
        LOGGER.log(System.Logger.Level.INFO, "Installed SecureVoteApplet in jCardSim");
    }

    public static void main(String[] args) throws IOException {
        String host = System.getenv().getOrDefault("SECUREVOTE_BRIDGE_HOST", "127.0.0.1");
        int port = Integer.parseInt(System.getenv().getOrDefault("SECUREVOTE_BRIDGE_PORT", "8081"));
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("SECUREVOTE_BRIDGE_PORT must be between 1 and 65535");
        }
        HttpServer server = start(new InetSocketAddress(host, port));
        LOGGER.log(System.Logger.Level.INFO, "SecureVote DEV Card Bridge listening on {0}", server.getAddress());
    }

    static HttpServer start(InetSocketAddress address) throws IOException {
        setDefaultHttpTimeout("sun.net.httpserver.maxReqTime");
        setDefaultHttpTimeout("sun.net.httpserver.maxRspTime");
        CardBridge bridge = new CardBridge();
        HttpServer server = HttpServer.create(address, 0);
        server.createContext("/", bridge::handle);
        server.setExecutor(Thread::startVirtualThread);
        server.start();
        return server;
    }

    private static void setDefaultHttpTimeout(String property) {
        if (System.getProperty(property) == null) {
            // The JDK 21 HTTP server interprets these properties in seconds.
            System.setProperty(property, "10");
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                route(exchange);
            } catch (RequestError error) {
                sendJson(exchange, error.status, Map.of("error", error.getMessage()));
            } catch (RuntimeException error) {
                LOGGER.log(System.Logger.Level.ERROR, "Card Bridge failure ({0})", error.getClass().getSimpleName());
                sendJson(exchange, 500, Map.of("error", "Card Bridge failure"));
            }
        }
    }

    private void route(HttpExchange exchange) throws IOException, RequestError {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/health")) {
            requireMethod(exchange, "GET");
            sendJson(exchange, 200, Map.of("status", "ok"));
            return;
        }
        if (path.equals("/card-sessions")) {
            requireMethod(exchange, "POST");
            String id = open(readStringField(exchange, "card_ref"));
            try {
                sendJson(exchange, 201, Map.of("card_session_id", id));
            } catch (IOException error) {
                resetSession(id);
                throw error;
            }
            return;
        }

        Matcher sessionPath = SESSION_PATH.matcher(path);
        if (!sessionPath.matches()) {
            throw new RequestError(404, "Endpoint not found");
        }
        String id = sessionPath.group(1);
        if (sessionPath.group(2) == null) {
            requireMethod(exchange, "DELETE");
            close(id);
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        requireMethod(exchange, "POST");
        byte[] command = parseCommand(readStringField(exchange, "command_hex"));
        sendJson(exchange, 200, Map.of("response_hex", HEX.formatHex(transmit(id, command))));
    }

    private static void requireMethod(HttpExchange exchange, String method) throws RequestError {
        if (!exchange.getRequestMethod().equals(method)) {
            exchange.getResponseHeaders().set("Allow", method);
            throw new RequestError(405, "Method not allowed");
        }
    }

    private static String readStringField(HttpExchange exchange, String field) throws IOException, RequestError {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new RequestError(422, "JSON body is too large");
        }
        try (JsonReader json = new JsonReader(new StringReader(new String(body, StandardCharsets.UTF_8)))) {
            json.setStrictness(Strictness.STRICT);
            json.beginObject();
            if (!json.hasNext() || !field.equals(json.nextName()) || json.peek() != JsonToken.STRING) {
                throw new RequestError(422, "Expected a JSON string field named " + field);
            }
            String value = json.nextString();
            json.endObject();
            if (json.peek() != JsonToken.END_DOCUMENT) {
                throw new RequestError(422, "Invalid JSON body");
            }
            return value;
        } catch (IOException | IllegalStateException error) {
            throw new RequestError(422, "Invalid JSON body");
        }
    }

    private static byte[] parseCommand(String hex) throws RequestError {
        if (hex.length() < 8 || hex.length() > MAX_SHORT_APDU_BYTES * 2
                || hex.length() % 2 != 0 || !UPPERCASE_HEX.matcher(hex).matches()) {
            throw new RequestError(422, "Expected an uppercase short APDU in hex");
        }
        byte[] command = HEX.parseHex(hex);
        if (command.length > 5) {
            int lc = Byte.toUnsignedInt(command[4]);
            if (lc == 0 || (command.length != 5 + lc && command.length != 6 + lc)) {
                throw new RequestError(422, "Inconsistent short APDU length");
            }
        }
        return command;
    }

    private synchronized String open(String cardRef) throws RequestError {
        if (!cardRef.equals("demo-card-01")) {
            throw new RequestError(422, "Unknown card_ref");
        }
        if (activeSession != null) {
            throw new RequestError(409, "Card session is already active");
        }
        activeSession = UUID.randomUUID().toString();
        return activeSession;
    }

    private synchronized byte[] transmit(String id, byte[] command) throws RequestError {
        requireSession(id);
        byte[] response = simulator.transmitCommand(command);
        LOGGER.log(System.Logger.Level.INFO, "jCardSim transmitCommand CLA={0} INS={1} request={2}B response={3}B SW={4}",
                HEX.toHexDigits(command[0]), HEX.toHexDigits(command[1]), command.length, response.length,
                HEX.formatHex(response, response.length - 2, response.length));
        return response;
    }

    private synchronized void close(String id) throws RequestError {
        requireSession(id);
        resetSession(id);
    }

    private synchronized void resetSession(String id) {
        if (id.equals(activeSession)) {
            simulator.reset();
            activeSession = null;
        }
    }

    private void requireSession(String id) throws RequestError {
        if (!id.equals(activeSession)) {
            throw new RequestError(404, "Card session not found");
        }
    }

    private static void sendJson(HttpExchange exchange, int status, Map<String, String> values) throws IOException {
        byte[] response = GSON.toJson(values).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, response.length);
        try (var body = exchange.getResponseBody()) {
            body.write(response);
        }
    }

    private static final class RequestError extends Exception {
        private final int status;

        private RequestError(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
