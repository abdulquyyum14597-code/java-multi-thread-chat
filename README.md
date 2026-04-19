# ✉ JavaChat — Multithreaded Chat Application

A real-time, multithreaded **Client-Server chat application** built in **pure Java** with a dark-themed **Swing GUI**. Supports multiple simultaneous clients, live user-list updates, and graceful disconnection handling.

> **Built with:** Java SE 17+ · Java Sockets · Java Swing · Multithreading

---

## ✨ Features

| Feature | Description |
|---|---|
| **Multi-Client Support** | Server handles unlimited concurrent clients via dedicated threads |
| **Real-Time Messaging** | Instant message broadcasting to all connected users |
| **Live Online Users** | Sidebar updates in real-time as users join and leave |
| **Dark-Themed GUI** | Modern, Catppuccin-inspired dark interface using Java Swing |
| **Styled Messages** | Colored usernames, timestamps, and italic system notifications |
| **Graceful Disconnects** | Clean shutdown — notifies other users and releases resources |
| **Custom Protocol** | Lightweight text-based protocol (`COMMAND::PAYLOAD`) for all communication |

---

## 🏗 Architecture

```
┌──────────────┐         TCP Socket         ┌──────────────────┐
│  ChatServer  │◄══════════════════════════► │  ChatClientGUI   │
│              │    (port 5000)              │  (Swing GUI)     │
│  ┌────────┐  │                            │  ┌────────────┐  │
│  │Handler │──┤  Per-client thread          │  │ ChatClient  │  │
│  │Handler │──┤  reads & broadcasts         │  │ (networking)│  │
│  │Handler │──┤                            │  └────────────┘  │
│  └────────┘  │                            └──────────────────┘
└──────────────┘         ▲       ▲
        ▲                │       │
        │           Client 2   Client 3  ...
   Shared Protocol
  (MessageProtocol)
```

- **Server** (`ChatServer` + `ClientHandler`) — Accepts connections, one thread per client, broadcasts messages to all.
- **Client** (`ChatClient` + `ChatClientGUI`) — Network backend + Swing frontend; listener thread receives messages while the EDT stays responsive.
- **Common** (`MessageProtocol`) — Shared constants and encoding utilities.

---

## 📁 Project Structure

```
java-chat-app/
├── README.md
└── src/
    ├── common/
    │   └── MessageProtocol.java      # Protocol constants & encoding utilities
    ├── server/
    │   ├── ChatServer.java           # Main server — accepts connections
    │   └── ClientHandler.java        # Per-client thread handler
    └── client/
        ├── ChatClient.java           # Client networking backend
        └── ChatClientGUI.java        # Swing GUI (login + chat views)
```

---

## 🚀 Getting Started

### Prerequisites

- **Java JDK 17** or later installed
- Terminal / Command Prompt

### 1. Compile

Open a terminal in the project root (`java-chat-app/`) and run:

```bash
# Windows
javac -d out src/common/*.java src/server/*.java src/client/*.java

# macOS / Linux
javac -d out src/common/*.java src/server/*.java src/client/*.java
```

This compiles all classes into the `out/` directory.

### 2. Start the Server

```bash
java -cp out server.ChatServer
```

You should see:
```
===========================================
   JavaChat Server started on port 5000
   Waiting for clients...
===========================================
```

### 3. Start Client(s)

Open **one or more** new terminal windows and run:

```bash
java -cp out client.ChatClientGUI
```

Enter the server address (`localhost` for local testing), port (`5000`), and a username, then click **Connect**.

---

## 🔧 Protocol Specification

All messages follow the format: `COMMAND::PAYLOAD`

| Command  | Direction       | Format                         | Description              |
|----------|-----------------|--------------------------------|--------------------------|
| `JOIN`   | Client → Server | `JOIN::username`               | Register a username      |
| `MSG`    | Client → Server | `MSG::messageText`             | Send a chat message      |
| `MSG`    | Server → Client | `MSG::senderName::messageText` | Broadcast a chat message |
| `QUIT`   | Client → Server | `QUIT::`                       | Graceful disconnect      |
| `USERS`  | Server → Client | `USERS::user1,user2,...`       | Online user list update  |
| `SYSTEM` | Server → Client | `SYSTEM::notification`         | System notification      |

---

## 🧵 Concurrency Model

- **Server**: Uses `CopyOnWriteArrayList` for thread-safe client tracking. Each client gets a dedicated `ClientHandler` thread.
- **Client**: A daemon `Listener` thread continuously reads server messages. All GUI updates are dispatched to Swing's **Event Dispatch Thread (EDT)** via `SwingUtilities.invokeLater()`.

---

## 🛠 Technologies

- Java SE 17
- `java.net.Socket` / `ServerSocket`
- `java.lang.Thread`
- `java.util.concurrent.CopyOnWriteArrayList`
- Java Swing (`javax.swing`)
- `java.util.function.Consumer` (functional callbacks)

---

## 📄 License

This project is open-source and available under the [MIT License](LICENSE).
