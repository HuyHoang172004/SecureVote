package com.securevote.app.transport

/**
 * APDU constants, command builders, and response parser for SecureVote Phase 1 (DEV/DEMO).
 */
object ApduProtocol {
    const val DEMO_AID_HEX = "F05356010002"
    const val CLA_ISO = "00"
    const val CLA_PROPRIETARY = "80"

    const val SELECT_COMMAND_HEX = "00A4040006F0535601000200"
    const val GET_VERSION_COMMAND_HEX = "8010000000"
    const val GET_DEMO_CARD_ID_COMMAND_HEX = "8070000000"

    const val SW_OK = "9000"
    const val CHALLENGE_BYTE_LENGTH = 32
    const val CHALLENGE_HEX_LENGTH = CHALLENGE_BYTE_LENGTH * 2
    const val CARD_ID_BYTE_LENGTH = 8
    const val VERSION_BYTE_LENGTH = 3

    private val HEX_REGEX = Regex("^[0-9A-F]+$")

    fun isValidHex(value: String, exactBytes: Int? = null): Boolean {
        if (value.isEmpty() || value.length % 2 != 0) return false
        if (!HEX_REGEX.matches(value)) return false
        if (exactBytes != null && value.length != exactBytes * 2) return false
        return true
    }

    fun buildEchoCommandHex(challengeHex: String): String {
        val normalized = challengeHex.trim().uppercase()
        require(isValidHex(normalized, CHALLENGE_BYTE_LENGTH)) {
            "Challenge must be exactly $CHALLENGE_HEX_LENGTH uppercase hex characters"
        }
        return "8071000020${normalized}20"
    }

    fun parseResponse(responseHex: String): ApduResponse {
        val normalized = responseHex.trim().uppercase()
        require(isValidHex(normalized) && normalized.length >= 4) {
            "Invalid APDU response hex: length=${normalized.length}"
        }
        val dataHex = normalized.substring(0, normalized.length - 4)
        val sw = normalized.substring(normalized.length - 4)
        return ApduResponse(dataHex = dataHex, sw = sw)
    }

    fun formatVersion(versionDataHex: String): String {
        val normalized = versionDataHex.trim().uppercase()
        require(isValidHex(normalized, VERSION_BYTE_LENGTH)) {
            "Expected 3-byte version hex, got '$versionDataHex'"
        }
        val major = normalized.substring(0, 2).toInt(16)
        val minor = normalized.substring(2, 4).toInt(16)
        val build = normalized.substring(4, 6).toInt(16)
        return "$major.$minor.$build"
    }

    fun describeSw(sw: String): String = when (sw.uppercase()) {
        "9000" -> "Thành công (9000)"
        "6700" -> "Sai độ dài Lc/Le (6700)"
        "6A82" -> "Không tìm thấy Applet / AID (6A82)"
        "6A86" -> "Sai P1/P2 (6A86)"
        "6D00" -> "INS không hỗ trợ (6D00)"
        "6E00" -> "CLA không hỗ trợ (6E00)"
        else -> "Lỗi Applet SW=$sw"
    }
}

data class ApduResponse(
    val dataHex: String,
    val sw: String
) {
    val isSuccess: Boolean get() = sw == ApduProtocol.SW_OK
}

class ApduStatusException(
    val commandName: String,
    val sw: String
) : Exception("$commandName thất bại: ${ApduProtocol.describeSw(sw)}")

class BridgeTransportException(
    val httpStatus: Int?,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)
