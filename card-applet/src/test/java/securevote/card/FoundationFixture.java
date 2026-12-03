package securevote.card;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

final class FoundationFixture {
    static final HexFormat HEX = HexFormat.of().withUpperCase();
    static final JsonObject DATA = read();

    private FoundationFixture() {}

    static String command(String name) {
        return DATA.getAsJsonObject("commands").get(name).getAsString();
    }

    static String expected(String name) {
        return DATA.getAsJsonObject("expected").get(name).getAsString();
    }

    private static JsonObject read() {
        Path path = Path.of("..", "tests", "fixtures", "apdu_vectors.json");
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read shared APDU vectors at " + path, exception);
        }
    }
}
