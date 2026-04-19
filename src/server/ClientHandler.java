package server;

import common.MessageProtocol;

import java.io.*;
import java.net.Socket;

/**
 * Handles communication with a single connected client.
 * Each instance runs on its own thread, reading messages from the client
 * and delegating broadcasts to the {@link ChatServer}.
 *
 * @author JavaChat
 * @version 1.0
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ChatServer server;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private volatile boolean running;
    private volatile boolean disconnected;

    /**
     * Creates a new handler for the given client socket.
     *
     * @param socket the client's socket connection
     * @param server the parent server instance for broadcasting
     */
    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        this.running = true;
        this.disconnected = false;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            String line;
            while (running && (line = in.readLine()) != null) {
                handleMessage(line);
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("[HANDLER] Connection lost for "
                        + (username != null ? username : "unknown") + ": " + e.getMessage());
            }
        } finally {
            disconnect();
        }
    }

    /**
     * Parses and routes an incoming protocol message.
     *
     * @param raw the raw protocol string received from the client
     */
    private void handleMessage(String raw) {
        String cmd = MessageProtocol.getCommand(raw);
        String payload = MessageProtocol.getPayload(raw);

        switch (cmd) {
            case MessageProtocol.CMD_JOIN:
                username = payload.trim();
                System.out.println("[SERVER] " + username + " joined the chat.");
                server.broadcast(MessageProtocol.encode(
                        MessageProtocol.CMD_SYSTEM, username + " joined the chat."));
                server.broadcastUserList();
                break;

            case MessageProtocol.CMD_MSG:
                if (username != null && !payload.isEmpty()) {
                    String formatted = MessageProtocol.encode(
                            MessageProtocol.CMD_MSG,
                            username + MessageProtocol.DELIMITER + payload);
                    server.broadcast(formatted);
                    System.out.println("[MSG] " + username + ": " + payload);
                }
                break;

            case MessageProtocol.CMD_QUIT:
                running = false;
                break;

            default:
                System.err.println("[HANDLER] Unknown command received: " + cmd);
                break;
        }
    }

    /**
     * Sends a message string to this client over the socket.
     *
     * @param message the protocol-encoded message to send
     */
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    /**
     * Returns this client's chosen display name.
     *
     * @return the username, or null if not yet joined
     */
    public String getUsername() {
        return username;
    }

    /**
     * Gracefully disconnects the client, notifies other users,
     * and releases all I/O resources. Safe to call multiple times.
     */
    private void disconnect() {
        if (disconnected) return;
        disconnected = true;
        running = false;

        server.removeClient(this);

        if (username != null) {
            server.broadcast(MessageProtocol.encode(
                    MessageProtocol.CMD_SYSTEM, username + " left the chat."));
            server.broadcastUserList();
        }

        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("[HANDLER] Error closing resources: " + e.getMessage());
        }
    }
}
