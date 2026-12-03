package securevote.card;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/** Foundation applet for the SecureVote DEV demo. */
public final class SecureVoteApplet extends Applet {
    private static final byte CLA_SECUREVOTE = (byte) 0x80;
    private static final byte INS_GET_VERSION = 0x10;
    private static final byte INS_GET_DEMO_CARD_ID = 0x70;
    private static final byte INS_ECHO_DEMO = 0x71;

    private static final short ECHO_LENGTH = 32;
    private static final short SHORT_LE_MAX = 256;
    private static final byte[] VERSION = {0x01, 0x00, 0x00};
    private static final byte[] DEMO_CARD_ID = {
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08
    };

    private final byte[] echoBuffer;

    private SecureVoteApplet() {
        echoBuffer = JCSystem.makeTransientByteArray(ECHO_LENGTH, JCSystem.CLEAR_ON_RESET);
    }

    public static void install(byte[] installParameters, short offset, byte length) {
        new SecureVoteApplet().register();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        if (buffer[ISO7816.OFFSET_CLA] != CLA_SECUREVOTE) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }
        if (buffer[ISO7816.OFFSET_P1] != 0 || buffer[ISO7816.OFFSET_P2] != 0) {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }

        switch (buffer[ISO7816.OFFSET_INS]) {
            case INS_GET_VERSION:
                sendReadResponse(apdu, buffer, VERSION);
                break;
            case INS_GET_DEMO_CARD_ID:
                sendReadResponse(apdu, buffer, DEMO_CARD_ID);
                break;
            case INS_ECHO_DEMO:
                echoChallenge(apdu, buffer);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private static void sendReadResponse(APDU apdu, byte[] buffer, byte[] response) {
        // Case 2S encodes the maximum response length as a zero Le byte.
        if (buffer[ISO7816.OFFSET_LC] != 0 || apdu.setOutgoing() != SHORT_LE_MAX) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        short length = (short) response.length;
        apdu.setOutgoingLength(length);
        apdu.sendBytesLong(response, (short) 0, length);
    }

    private void echoChallenge(APDU apdu, byte[] buffer) {
        if (buffer[ISO7816.OFFSET_LC] != ECHO_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        short received = apdu.setIncomingAndReceive();
        if (apdu.getIncomingLength() != ECHO_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        short dataOffset = apdu.getOffsetCdata();
        short copied = 0;
        while (copied < ECHO_LENGTH) {
            if (received <= 0 || received > ECHO_LENGTH - copied) {
                ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
            }
            copied = Util.arrayCopyNonAtomic(buffer, dataOffset, echoBuffer, copied, received);
            if (copied < ECHO_LENGTH) {
                received = apdu.receiveBytes(dataOffset);
            }
        }

        if (apdu.setOutgoing() != ECHO_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        apdu.setOutgoingLength(ECHO_LENGTH);
        apdu.sendBytesLong(echoBuffer, (short) 0, ECHO_LENGTH);
    }
}
