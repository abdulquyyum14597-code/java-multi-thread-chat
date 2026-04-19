package client;

import common.MessageProtocol;

import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Networking backend for the chat client.
 * Manages the socket connection, sending and receiving messages.
 * Uses functional callbacks to decouple from the GUI layer.
 *
 * @author JavaChat
 * @version 1.0
 */
public class ChatClient {

    private final String host;
    private final int port;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean connected;

    /** Callback for chat messages — receives [senderName, messageText]. */
    private Consumer<String[]> onMessageReceived;

    /** Callback for system notifications (joins, leaves, etc.). */
    private Consumer<String> onSystemMessage;

    /** Callback for online user list updates. */
    private Consumer<String[]> onUserListUpdated;

    /** Callback fired when the connection is lost unexpectedly. */
    private Runnable onDisconnected;

    /**
     * Creates a client targeting the given server.
     *
     * @param host the server hostname or IP
     * @param port the server port
     */
    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // --- Callback Setters ---

    public void setOnMessageReceived(Consumer<String[]> cb) { this.onMessageReceived = cb; }
    public void setOnSystemMessage(Consumer<String> cb)     { this.onSystemMessage = cb; }
    public void setOnUserListUpdated(Consumer<String[]> cb) { this.onUserListUpdated = cb; }
    public void setOnDisconnected(Runnable cb)              { this.onDisconnected = cb; }

    /**
     * Connects to the server and starts a background listener thread.
     *
     * @param username the display name to register with
     * @throws IOException if the connection cannot be established
     */
    public void connect(String username) throws IOException {
        socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        connected = true;

        // Register with the server
        out.println(MessageProtocol.encode(MessageProtocol.CMD_JOIN, username));

        // Background thread for incoming messages
        Thread listener = new Thread(this::listenForMessages, "ChatClient-Listener");
        listener.setDaemon(true);
        listener.start();
    }

    /**
     * Continuously reads from the server and dispatches messages
     * to the appropriate callback based on the protocol command.
     */
    private void listenForMessages() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                String cmd = MessageProtocol.getCommand(line);
                String payload = MessageProtocol.getPayload(line);

                switch (cmd) {
                    case MessageProtocol.CMD_MSG:
                        if (onMessageReceived != null) {
                            // Payload format: senderName::messageText
                            String sender = MessageProtocol.getCommand(payload);
                            String text = MessageProtocol.getPayload(payload);
                            onMessageReceived.accept(new String[]{sender, text});
                        }
                        break;

                    case MessageProtocol.CMD_SYSTEM:
                        if (onSystemMessage != null) {
                            onSystemMessage.accept(payload);
                        }
                        break;

                    case MessageProtocol.CMD_USERS:
                        if (onUserListUpdated != null) {
                            String[] users = payload.isEmpty()
                                    ? new String[0]
                                    : payload.split(",");
                            onUserListUpdated.accept(users);
                        }
                        break;

                    default:
                        break;
                }
            }
        } catch (IOException e) {
            if (connected) {
                System.err.println("[CLIENT] Connection lost: " + e.getMessage());
            }
        } finally {
            if (connected) {
                connected = false;
                if (onDisconnected != null) {
                    onDisconnected.run();
                }
            }
        }
    }

    /**
     * Sends a chat message to the server.
     *
     * @param message the message text to send
     */
    public void sendMessage(String message) {
        if (connected && out != null) {
            out.println(MessageProtocol.encode(MessageProtocol.CMD_MSG, message));
        }
    }

    /**
     * Gracefully disconnects from the server.
     * Sends a QUIT command and closes all I/O resources.
     */
    public void disconnect() {
        if (!connected) return;
        connected = false;

        try {
            if (out != null) {
                out.println(MessageProtocol.encode(MessageProtocol.CMD_QUIT, ""));
            }
            if (in != null)  in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("[CLIENT] Error during disconnect: " + e.getMessage());
        }
    }

    /**
     * Returns whether the client is currently connected.
     *
     * @return true if connected to the server
     */
    public boolean isConnected() {
        return connected;
    }
}
