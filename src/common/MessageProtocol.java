package common;

/**
 * Defines the communication protocol between client and server.
 * All messages follow the format: COMMAND::PAYLOAD
 * 
 * @author JavaChat
 * @version 1.0
 */
public final class MessageProtocol {

    /** Delimiter separating protocol fields. */
    public static final String DELIMITER = "::";

    /** Client sends on joining. Format: JOIN::username */
    public static final String CMD_JOIN = "JOIN";

    /** Chat message. Client sends MSG::text, Server broadcasts MSG::sender::text */
    public static final String CMD_MSG = "MSG";

    /** Client sends on quitting. Format: QUIT:: */
    public static final String CMD_QUIT = "QUIT";

    /** Server broadcasts user list. Format: USERS::user1,user2,... */
    public static final String CMD_USERS = "USERS";

    /** Server broadcasts system notifications. Format: SYSTEM::message */
    public static final String CMD_SYSTEM = "SYSTEM";

    /** Default server port. */
    public static final int DEFAULT_PORT = 5000;

    private MessageProtocol() {
        // Utility class — prevent instantiation
    }

    /**
     * Constructs a protocol message from a command and payload.
     *
     * @param command the protocol command (e.g., CMD_MSG)
     * @param payload the message payload
     * @return the encoded protocol string
     */
    public static String encode(String command, String payload) {
        return command + DELIMITER + payload;
    }

    /**
     * Extracts the command portion from a raw protocol message.
     * Returns everything before the first delimiter.
     *
     * @param rawMessage the full protocol message
     * @return the command string, or empty string if invalid
     */
    public static String getCommand(String rawMessage) {
        if (rawMessage == null || !rawMessage.contains(DELIMITER)) {
            return "";
        }
        return rawMessage.substring(0, rawMessage.indexOf(DELIMITER));
    }

    /**
     * Extracts the payload portion from a raw protocol message.
     * Returns everything after the first delimiter (preserves nested delimiters).
     *
     * @param rawMessage the full protocol message
     * @return the payload string, or empty string if invalid
     */
    public static String getPayload(String rawMessage) {
        if (rawMessage == null || !rawMessage.contains(DELIMITER)) {
            return "";
        }
        return rawMessage.substring(rawMessage.indexOf(DELIMITER) + DELIMITER.length());
    }
}
