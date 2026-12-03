package securevote.card;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static securevote.card.FoundationFixture.DATA;
import static securevote.card.FoundationFixture.HEX;
import static securevote.card.FoundationFixture.command;
import static securevote.card.FoundationFixture.expected;

import com.google.gson.JsonObject;
import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.base.SimulatorRuntime;
import com.licel.jcardsim.utils.AIDUtil;
import org.junit.Before;
import org.junit.Test;

public class SecureVoteAppletTest {
    private Simulator simulator;

    @Before
    public void installApplet() {
        simulator = new Simulator(new SimulatorRuntime());
        simulator.installApplet(AIDUtil.create(DATA.get("aid_hex").getAsString()), SecureVoteApplet.class);
    }

    @Test
    public void selectsAndReadsDemoMetadata() {
        assertTrue(transmit(command("select")).endsWith("9000"));
        assertEquals(expected("version_response"), transmit(command("version")));
        assertEquals(expected("example_card_id_response"), transmit(command("card_id")));
    }

    @Test
    public void echoesBothSharedVectorAndDifferentInput() {
        assertTrue(transmit(command("select")).endsWith("9000"));
        assertEquals(expected("echo_response"), transmit(command("echo")));

        // A second payload demonstrates that the response depends on incoming bytes.
        byte[] challenge = HEX.parseHex(DATA.get("challenge_hex").getAsString());
        for (int index = 0; index < challenge.length; index++) {
            challenge[index] ^= (byte) 0xFF;
        }
        String otherChallenge = HEX.formatHex(challenge);
        assertEquals(otherChallenge + "9000", transmit("8071000020" + otherChallenge + "20"));
    }

    @Test
    public void rejectsNegativeVectors() {
        JsonObject negative = DATA.getAsJsonObject("negative");
        String badAid = negative.getAsJsonObject("bad_aid").get("command").getAsString();
        assertNotEquals("9000", status(transmit(badAid)));
        assertTrue(transmit(command("select")).endsWith("9000"));
        assertNotEquals("9000", status(transmit(badAid)));
        assertTrue(transmit(command("select")).endsWith("9000"));

        for (String name : new String[] {"bad_ins", "bad_cla", "bad_p1", "bad_echo_length"}) {
            JsonObject vector = negative.getAsJsonObject(name);
            assertEquals(name, vector.get("sw").getAsString(), transmit(vector.get("command").getAsString()));
        }
        assertEquals("6A86", transmit("8010000100"));
    }

    @Test
    public void rejectsWrongAndMissingExpectedEchoLength() {
        assertTrue(transmit(command("select")).endsWith("9000"));
        String withoutLe = command("echo").substring(0, command("echo").length() - 2);
        assertEquals("6700", transmit(withoutLe + "1F"));
        assertEquals("6700", transmit(withoutLe + "00"));
        assertEquals("6700", transmit(withoutLe));
    }

    @Test
    public void resetRequiresSelectionAgainAndPreservesInstalledApplet() {
        assertTrue(transmit(command("select")).endsWith("9000"));
        simulator.reset();

        assertNotEquals("9000", status(transmit(command("version"))));
        assertTrue(transmit(command("select")).endsWith("9000"));
        assertEquals(expected("version_response"), transmit(command("version")));
    }

    private String transmit(String commandHex) {
        String result = HEX.formatHex(simulator.transmitCommand(HEX.parseHex(commandHex)));
        System.out.printf("jCardSim → SecureVoteApplet DEV test: %s → %s%n", commandHex, result);
        return result;
    }

    private static String status(String response) {
        return response.substring(response.length() - 4);
    }
}
