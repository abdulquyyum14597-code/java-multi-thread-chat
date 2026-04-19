package client;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Swing-based graphical interface for the JavaChat client.
 * Features a dark-themed login view and a chat view with
 * styled messages and an online-users sidebar.
 *
 * <p>All network callbacks are dispatched to the EDT via
 * {@link SwingUtilities#invokeLater} to ensure thread safety.</p>
 *
 * @author JavaChat
 * @version 1.0
 */
public class ChatClientGUI extends JFrame {

    // ── Color Palette (Catppuccin-inspired Dark Theme) ──────────────
    private static final Color BG_DARK     = new Color(30, 30, 46);
    private static final Color BG_MEDIUM   = new Color(45, 45, 68);
    private static final Color BG_LIGHT    = new Color(58, 58, 82);
    private static final Color ACCENT      = new Color(137, 180, 250);
    private static final Color TEXT_PRIMARY = new Color(205, 214, 244);
    private static final Color TEXT_DIM     = new Color(147, 153, 178);
    private static final Color SYSTEM_CLR  = new Color(166, 227, 161);
    private static final Color ERROR_CLR   = new Color(243, 139, 168);
    private static final Color SENDER_CLR  = new Color(180, 190, 254);

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm");

    // ── UI Components ───────────────────────────────────────────────
    private CardLayout cardLayout;
    private JPanel mainPanel;

    // Login view
    private JTextField serverField;
    private JTextField portField;
    private JTextField usernameField;
    private JButton connectBtn;
    private JLabel statusLabel;

    // Chat view
    private JTextPane messageArea;
    private StyledDocument styledDoc;
    private JTextField inputField;
    private JButton sendBtn;
    private JButton disconnectBtn;
    private DefaultListModel<String> userListModel;
    private JList<String> userList;

    // Backend
    private ChatClient client;
    private String currentUsername;

    /**
     * Constructs and lays out the main application window.
     */
    public ChatClientGUI() {
        super("JavaChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 660);
        setMinimumSize(new Dimension(720, 500));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.setBackground(BG_DARK);

        mainPanel.add(buildLoginPanel(), "login");
        mainPanel.add(buildChatPanel(), "chat");
        add(mainPanel);
        cardLayout.show(mainPanel, "login");

        // Graceful shutdown on window close
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (client != null) client.disconnect();
            }
        });
    }

    // ════════════════════════════════════════════════════════════════
    //  LOGIN PANEL
    // ════════════════════════════════════════════════════════════════

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BG_DARK);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        JLabel title = new JLabel("\u2709  JavaChat", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 34));
        title.setForeground(ACCENT);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        JLabel subtitle = new JLabel("Multithreaded Chat Application", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(TEXT_DIM);
        gbc.gridy = 1;
        panel.add(subtitle, gbc);

        gbc.gridy = 2;
        panel.add(Box.createVerticalStrut(24), gbc);

        // Server
        gbc.gridwidth = 1;
        gbc.gridy = 3; gbc.gridx = 0;
        panel.add(makeLabel("Server"), gbc);
        serverField = makeTextField("localhost");
        gbc.gridx = 1;
        panel.add(serverField, gbc);

        // Port
        gbc.gridy = 4; gbc.gridx = 0;
        panel.add(makeLabel("Port"), gbc);
        portField = makeTextField("5000");
        gbc.gridx = 1;
        panel.add(portField, gbc);

        // Username
        gbc.gridy = 5; gbc.gridx = 0;
        panel.add(makeLabel("Username"), gbc);
        usernameField = makeTextField("");
        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        // Connect button
        connectBtn = new JButton("Connect");
        styleButton(connectBtn, ACCENT, BG_DARK);
        connectBtn.setBorder(BorderFactory.createEmptyBorder(12, 50, 12, 50));
        connectBtn.addActionListener(e -> handleConnect());
        gbc.gridy = 6; gbc.gridx = 0; gbc.gridwidth = 2;
        gbc.insets = new Insets(24, 8, 8, 8);
        panel.add(connectBtn, gbc);

        // Status label
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(ERROR_CLR);
        gbc.gridy = 7;
        gbc.insets = new Insets(4, 8, 8, 8);
        panel.add(statusLabel, gbc);

        // Enter key in username field triggers connect
        usernameField.addActionListener(e -> handleConnect());

        return panel;
    }

    // ════════════════════════════════════════════════════════════════
    //  CHAT PANEL
    // ════════════════════════════════════════════════════════════════

    private JPanel buildChatPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);

        // ── Header bar ──
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_MEDIUM);
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel headerTitle = new JLabel("\u2709  JavaChat");
        headerTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerTitle.setForeground(ACCENT);
        header.add(headerTitle, BorderLayout.WEST);

        disconnectBtn = new JButton("Disconnect");
        styleButton(disconnectBtn, ERROR_CLR, BG_DARK);
        disconnectBtn.setBorder(BorderFactory.createEmptyBorder(6, 18, 6, 18));
        disconnectBtn.addActionListener(e -> handleDisconnect());
        header.add(disconnectBtn, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        // ── Message area (JTextPane for styled text) ──
        messageArea = new JTextPane();
        messageArea.setEditable(false);
        messageArea.setBackground(BG_DARK);
        messageArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        styledDoc = messageArea.getStyledDocument();

        JScrollPane chatScroll = new JScrollPane(messageArea);
        chatScroll.setBorder(BorderFactory.createEmptyBorder());
        chatScroll.getViewport().setBackground(BG_DARK);

        // ── Online users sidebar ──
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setBackground(BG_MEDIUM);
        userList.setForeground(TEXT_PRIMARY);
        userList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userList.setSelectionBackground(BG_LIGHT);
        userList.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JPanel usersPanel = new JPanel(new BorderLayout());
        usersPanel.setBackground(BG_MEDIUM);

        JLabel usersTitle = new JLabel("  Online Users");
        usersTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        usersTitle.setForeground(ACCENT);
        usersTitle.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        usersPanel.add(usersTitle, BorderLayout.NORTH);

        JScrollPane usersScroll = new JScrollPane(userList);
        usersScroll.setBorder(BorderFactory.createEmptyBorder());
        usersScroll.setPreferredSize(new Dimension(165, 0));
        usersPanel.add(usersScroll, BorderLayout.CENTER);

        // Split pane: messages | users
        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, chatScroll, usersPanel);
        splitPane.setResizeWeight(1.0);
        splitPane.setDividerSize(2);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(splitPane, BorderLayout.CENTER);

        // ── Input bar ──
        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setBackground(BG_MEDIUM);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputField.setBackground(BG_LIGHT);
        inputField.setForeground(TEXT_PRIMARY);
        inputField.setCaretColor(TEXT_PRIMARY);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BG_LIGHT, 1),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        inputField.addActionListener(e -> handleSend());
        inputPanel.add(inputField, BorderLayout.CENTER);

        sendBtn = new JButton("Send");
        styleButton(sendBtn, ACCENT, BG_DARK);
        sendBtn.setBorder(BorderFactory.createEmptyBorder(9, 28, 9, 28));
        sendBtn.addActionListener(e -> handleSend());
        inputPanel.add(sendBtn, BorderLayout.EAST);

        panel.add(inputPanel, BorderLayout.SOUTH);
        return panel;
    }

    // ════════════════════════════════════════════════════════════════
    //  EVENT HANDLERS
    // ════════════════════════════════════════════════════════════════

    /** Validates inputs and connects to the server on a background thread. */
    private void handleConnect() {
        String host = serverField.getText().trim();
        String portStr = portField.getText().trim();
        String name = usernameField.getText().trim();

        if (host.isEmpty() || portStr.isEmpty() || name.isEmpty()) {
            statusLabel.setText("All fields are required.");
            return;
        }
        if (name.contains("::")) {
            statusLabel.setText("Username cannot contain '::'.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
        } catch (NumberFormatException e) {
            statusLabel.setText("Invalid port number.");
            return;
        }

        connectBtn.setEnabled(false);
        statusLabel.setForeground(TEXT_DIM);
        statusLabel.setText("Connecting...");
        currentUsername = name;

        // Connect off the EDT to prevent UI freeze
        new Thread(() -> {
            try {
                client = new ChatClient(host, port);
                setupCallbacks();
                client.connect(name);

                SwingUtilities.invokeLater(() -> {
                    cardLayout.show(mainPanel, "chat");
                    setTitle("JavaChat \u2014 " + name);
                    inputField.requestFocusInWindow();
                });
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setForeground(ERROR_CLR);
                    statusLabel.setText("Connection failed: " + ex.getMessage());
                    connectBtn.setEnabled(true);
                });
            }
        }, "ConnectThread").start();
    }

    /** Wires ChatClient callbacks to update the GUI on the EDT. */
    private void setupCallbacks() {
        client.setOnMessageReceived(data ->
                SwingUtilities.invokeLater(() -> appendMessage(data[0], data[1])));

        client.setOnSystemMessage(msg ->
                SwingUtilities.invokeLater(() -> appendSystemMessage(msg)));

        client.setOnUserListUpdated(users ->
                SwingUtilities.invokeLater(() -> updateUserList(users)));

        client.setOnDisconnected(() ->
                SwingUtilities.invokeLater(() -> {
                    appendSystemMessage("Disconnected from server.");
                    handleDisconnect();
                }));
    }

    /** Disconnects the client and resets the UI to the login view. */
    private void handleDisconnect() {
        if (client != null) {
            client.disconnect();
            client = null;
        }
        cardLayout.show(mainPanel, "login");
        setTitle("JavaChat");
        connectBtn.setEnabled(true);
        statusLabel.setText(" ");
        userListModel.clear();
        messageArea.setText("");
    }

    /** Sends the current input text and clears the field. */
    private void handleSend() {
        String text = inputField.getText().trim();
        if (!text.isEmpty() && client != null && client.isConnected()) {
            client.sendMessage(text);
            inputField.setText("");
        }
        inputField.requestFocusInWindow();
    }

    // ════════════════════════════════════════════════════════════════
    //  MESSAGE DISPLAY HELPERS
    // ════════════════════════════════════════════════════════════════

    /** Appends a styled chat message (timestamp + sender + text). */
    private void appendMessage(String sender, String text) {
        String time = LocalTime.now().format(TIME_FMT);
        try {
            Style ts = styledDoc.addStyle("ts", null);
            StyleConstants.setForeground(ts, TEXT_DIM);
            StyleConstants.setFontSize(ts, 11);

            Style ns = styledDoc.addStyle("ns", null);
            StyleConstants.setForeground(ns,
                    sender.equals(currentUsername) ? ACCENT : SENDER_CLR);
            StyleConstants.setBold(ns, true);
            StyleConstants.setFontSize(ns, 14);

            Style ms = styledDoc.addStyle("ms", null);
            StyleConstants.setForeground(ms, TEXT_PRIMARY);
            StyleConstants.setFontSize(ms, 14);

            styledDoc.insertString(styledDoc.getLength(), "[" + time + "] ", ts);
            styledDoc.insertString(styledDoc.getLength(), sender + ": ", ns);
            styledDoc.insertString(styledDoc.getLength(), text + "\n", ms);
        } catch (BadLocationException ignored) { }
        scrollToBottom();
    }

    /** Appends a green italic system notification. */
    private void appendSystemMessage(String text) {
        String time = LocalTime.now().format(TIME_FMT);
        try {
            Style ss = styledDoc.addStyle("ss", null);
            StyleConstants.setForeground(ss, SYSTEM_CLR);
            StyleConstants.setItalic(ss, true);
            StyleConstants.setFontSize(ss, 12);

            styledDoc.insertString(styledDoc.getLength(),
                    "[" + time + "] \u25CF " + text + "\n", ss);
        } catch (BadLocationException ignored) { }
        scrollToBottom();
    }

    /** Refreshes the online users sidebar. */
    private void updateUserList(String[] users) {
        userListModel.clear();
        for (String u : users) {
            if (!u.trim().isEmpty()) {
                userListModel.addElement("  \u25CF " + u.trim());
            }
        }
    }

    private void scrollToBottom() {
        messageArea.setCaretPosition(styledDoc.getLength());
    }

    // ════════════════════════════════════════════════════════════════
    //  UI FACTORY HELPERS
    // ════════════════════════════════════════════════════════════════

    private JLabel makeLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        label.setForeground(TEXT_DIM);
        return label;
    }

    private JTextField makeTextField(String defaultText) {
        JTextField field = new JTextField(defaultText, 18);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(BG_MEDIUM);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BG_LIGHT, 1),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        return field;
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // ════════════════════════════════════════════════════════════════
    //  ENTRY POINT
    // ════════════════════════════════════════════════════════════════

    /**
     * Launches the JavaChat client GUI.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                        UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }

            new ChatClientGUI().setVisible(true);
        });
    }
}
