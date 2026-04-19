package server;

import common.MessageProtocol;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * The main Chat Server application.
 * Listens for incoming client connections and delegates each to a
 * dedicated {@link ClientHandler} thread. Manages the global client
 * list and message broadcasting.
 *
 * <p>Usage: {@code java server.ChatServer [port]}</p>
 *
 * @author JavaChat
 * @version 1.0
 */
public class ChatServer {

    private final int port;
    private ServerSocket serverSocket;
    private final List<ClientHandler> clients;
    private volatile boolean running;

    /**
     * Constructs a ChatServer bound to the specified port.
     *
     * @param port the TCP port to listen on
     */
    public ChatServer(int port) {
        this.port = port;
        this.clients = new CopyOnWriteArrayList<>();
    }

    /**
     * Starts the server and enters the accept-loop.
     * Blocks indefinitely, spawning a new thread for each client.
     */
    public void start() {
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            System.out.println("===========================================");
            System.out.println("   JavaChat Server started on port " + port);
            System.out.println("   Waiting for clients...");
            System.out.println("===========================================");

            while (running) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New connection from "
                        + clientSocket.getInetAddress().getHostAddress());

                ClientHandler handler = new ClientHandler(clientSocket, this);
                clients.add(handler);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("[SERVER] Fatal error: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    /**
     * Broadcasts a protocol message to every connected client.
     *
     * @param message the encoded protocol message
     */
    public void broadcast(String message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    /**
     * Removes a disconnected client from the active list.
     *
     * @param handler the client handler to remove
     */
    public void removeClient(ClientHandler handler) {
        clients.remove(handler);
        System.out.println("[SERVER] Client removed. Active clients: " + clients.size());
    }

    /**
     * Sends the current list of connected usernames to all clients.
     */
    public void broadcastUserList() {
        String userList = clients.stream()
                .map(ClientHandler::getUsername)
                .filter(name -> name != null && !name.isEmpty())
                .collect(Collectors.joining(","));
        broadcast(MessageProtocol.encode(MessageProtocol.CMD_USERS, userList));
    }

    /**
     * Stops the server and releases the server socket.
     */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Shutdown error: " + e.getMessage());
        }
        System.out.println("[SERVER] Server stopped.");
    }

    /**
     * Entry point. Accepts an optional port argument.
     *
     * @param args optional: [port]
     */
    public static void main(String[] args) {
        int port = MessageProtocol.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("[SERVER] Invalid port argument. Using default: " + port);
            }
        }
        new ChatServer(port).start();
    }
}
