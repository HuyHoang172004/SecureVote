package securevote.card;

import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.base.SimulatorRuntime;
import com.licel.jcardsim.utils.AIDUtil;
import java.util.HexFormat;
import javax.smartcardio.ResponseAPDU;
import javacard.framework.APDU;
import javacard.framework.AID;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.security.ECPublicKey;
import javacard.security.KeyBuilder;
import javacard.security.KeyPair;
import javacard.security.Signature;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class SimulatorCapabilityTest {
    @Test
    public void signsAndVerifiesWithP256Sha256() {
        Simulator simulator = new Simulator(new SimulatorRuntime());
        AID probeAid = AIDUtil.create("F0535601007F");
        simulator.installApplet(probeAid, SigningCapabilityApplet.class);
        assertEquals(0x9000, new ResponseAPDU(simulator.transmitCommand(AIDUtil.select(probeAid))).getSW());

        HexFormat hex = HexFormat.of();
        ResponseAPDU result = new ResponseAPDU(simulator.transmitCommand(hex.parseHex("8001000000")));
        assertEquals("ECDSA sign, verify and reject changed data", 0x9000, result.getSW());
        assertArrayEquals("P-256 field prime and group order",
                hex.parseHex("FFFFFFFF00000001000000000000000000000000FFFFFFFFFFFFFFFFFFFFFFFF"
                        + "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551"),
                result.getData());
    }

    public static final class SigningCapabilityApplet extends Applet {
        public static void install(byte[] data, short offset, byte length) {
            new SigningCapabilityApplet().register();
        }

        @Override
        public void process(APDU apdu) {
            if (selectingApplet()) {
                return;
            }

            KeyPair pair = new KeyPair(KeyPair.ALG_EC_FP, KeyBuilder.LENGTH_EC_FP_256);
            pair.genKeyPair();
            ECPublicKey publicKey = (ECPublicKey) pair.getPublic();

            byte[] message = {0x11, 0x22, 0x33};
            byte[] signed = new byte[80];
            Signature signature = Signature.getInstance(Signature.ALG_ECDSA_SHA_256, false);
            signature.init(pair.getPrivate(), Signature.MODE_SIGN);
            short size = signature.sign(message, (short) 0, (short) message.length, signed, (short) 0);
            signature.init(publicKey, Signature.MODE_VERIFY);
            boolean valid = signature.verify(message, (short) 0, (short) message.length, signed, (short) 0, size);
            message[0] ^= 1;
            boolean tampered = signature.verify(message, (short) 0, (short) message.length, signed, (short) 0, size);
            if (!valid || tampered) {
                ISOException.throwIt(ISO7816.SW_DATA_INVALID);
            }

            byte[] domainParameters = new byte[64];
            short fieldSize = publicKey.getField(domainParameters, (short) 0);
            short orderSize = publicKey.getR(domainParameters, fieldSize);
            apdu.setOutgoing();
            apdu.setOutgoingLength((short) (fieldSize + orderSize));
            apdu.sendBytesLong(domainParameters, (short) 0, (short) (fieldSize + orderSize));
        }
    }
}
