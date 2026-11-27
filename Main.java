import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;

/**
 * Main.java
 * Main GUI Application for ClipLAN – LAN Clipboard Sharing.
 * 
 * Features:
 * - Simple and elegant dark & teal theme matching ClipLAN branding.
 * - Start Server or Connect to an existing Server on LAN.
 * - Read from and copy to the system clipboard using AWT.
 * - Real-time sending and receiving of clipboard text over sockets.
 * - Persistent message history saved to 'history.txt'.
 * - Comprehensive error handling and status notifications.
 */
public class Main extends JFrame implements Server.ServerEventListener, Client.ClientEventListener {

    private static final long serialVersionUID = 1L;

    // History file name
    private static final String HISTORY_FILE = "history.txt";

    // Networking references
    private transient Server server;
    private transient Client client;
    private boolean isHosting = false;

    // Buffer to store the most recently received clipboard text
    private String latestReceivedText = "";

    // GUI Components - Top Configuration
    private JTextField usernameField;
    private JTextField ipField;
    private JTextField portField;
    private JButton startServerButton;
    private JButton connectButton;
    private JButton disconnectButton;
    private JLabel statusLabel;

    // GUI Components - Middle Section (Send & Receive)
    private JTextArea sendTextArea;
    private JButton pasteClipboardButton;
    private JButton sendButton;
    private JButton clearSendButton;

    private JTextArea receivedTextArea;
    private JButton copyReceivedButton;
    private JButton clearReceivedButton;

    // GUI Components - Bottom Section (History & Tools)
    private JButton viewHistoryButton;
    private JButton clearHistoryButton;

    // Color Palette matching ClipLAN Dark & Teal Branding (#222831, #31363F,
    // #76ABAE, #EEEEEE)
    private static final Color BG_DARK = new Color(34, 40, 49); // Window background (#222831)
    private static final Color PANEL_BG = new Color(49, 54, 63); // Panel card background (#31363F)
    private static final Color INPUT_BG = new Color(24, 28, 35); // Text input background
    private static final Color TEXT_MAIN = new Color(238, 238, 238); // Main text color (#EEEEEE)
    private static final Color TEXT_MUTED = new Color(160, 168, 178); // Muted label color
    private static final Color BORDER_COLOR = new Color(65, 72, 84); // Card border
    private static final Color ACCENT_TEAL = new Color(118, 171, 174); // Primary Teal brand color (#76ABAE)
    private static final Color ACCENT_GREEN = new Color(52, 168, 83); // Success / Start
    private static final Color ACCENT_RED = new Color(220, 53, 69); // Danger / Stop
    private static final Color ACCENT_GRAY = new Color(60, 66, 78); // Neutral button

    public Main() {
        super("ClipLAN – LAN Clipboard Sharing");
        initializeUI();
    }

    /**
     * Constructs and styles the complete Swing user interface.
     */
    private void initializeUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(880, 720);
        setMinimumSize(new Dimension(800, 620));
        setLocationRelativeTo(null); // Center on screen

        // Set Window & Taskbar Icon from assets/icon.png
        loadAndSetWindowIcon();

        // Root panel with dark background
        JPanel rootPanel = new JPanel(new BorderLayout(12, 12));
        rootPanel.setBackground(BG_DARK);
        rootPanel.setBorder(new EmptyBorder(14, 14, 14, 14));
        setContentPane(rootPanel);

        // 1. Top Panel: Title, Connection Controls & LAN Help
        JPanel topContainer = new JPanel(new BorderLayout(8, 8));
        topContainer.setBackground(BG_DARK);

        // App Title Banner with HD Logo
        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandRow.setBackground(BG_DARK);

        BufferedImage hdLogo = loadHDLogo();
        if (hdLogo != null) {
            HDLogoComponent logoComp = new HDLogoComponent(hdLogo, 42);
            brandRow.add(logoComp);

            JLabel subtitleLabel = new JLabel("– LAN Clipboard Sharing", JLabel.LEFT);
            subtitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
            subtitleLabel.setForeground(TEXT_MAIN);
            brandRow.add(subtitleLabel);
        } else {
            JLabel titleLabel = new JLabel("ClipLAN – LAN Clipboard Sharing", JLabel.LEFT);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
            titleLabel.setForeground(TEXT_MAIN);
            brandRow.add(titleLabel);
        }

        // LAN Instruction banner
        JLabel instructionLabel = new JLabel(
                "<html><b>LAN Connection Tip:</b> To host, click <b>'Start Server'</b> (port 5000). " +
                        "To connect from another laptop, find the host's IPv4 address by running <code>ipconfig</code> in CMD, "
                        +
                        "enter it below, and click <b>'Connect'</b>.</html>");
        instructionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        instructionLabel.setForeground(TEXT_MUTED);

        JPanel titlePanel = new JPanel(new BorderLayout(4, 6));
        titlePanel.setBackground(BG_DARK);
        titlePanel.add(brandRow, BorderLayout.NORTH);
        titlePanel.add(instructionLabel, BorderLayout.SOUTH);
        topContainer.add(titlePanel, BorderLayout.NORTH);

        // Connection Control Card
        JPanel connectionPanel = new JPanel(new GridBagLayout());
        connectionPanel.setBackground(PANEL_BG);
        connectionPanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 12, 10, 12)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: Username, Server IP, Port
        gbc.gridx = 0;
        gbc.gridy = 0;
        connectionPanel.add(createLabel("Your Name:"), gbc);

        gbc.gridx = 1;
        String defaultUser = "User-" + (int) (Math.random() * 900 + 100);
        usernameField = createTextField(defaultUser, 10);
        connectionPanel.add(usernameField, gbc);

        gbc.gridx = 2;
        connectionPanel.add(createLabel("Server IP:"), gbc);

        gbc.gridx = 3;
        ipField = createTextField("127.0.0.1", 12);
        ipField.setToolTipText("Enter the Host's IPv4 address (e.g. 192.168.1.15). Use 127.0.0.1 for local testing.");
        connectionPanel.add(ipField, gbc);

        gbc.gridx = 4;
        connectionPanel.add(createLabel("Port:"), gbc);

        gbc.gridx = 5;
        portField = createTextField("5000", 6);
        connectionPanel.add(portField, gbc);

        // Row 2: Action Buttons
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 6;
        JPanel buttonsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        buttonsRow.setBackground(PANEL_BG);

        startServerButton = createButton("Start Server", ACCENT_GREEN);
        startServerButton.setToolTipText("Start hosting on this computer");
        startServerButton.addActionListener(e -> handleStartServer());
        buttonsRow.add(startServerButton);

        connectButton = createButton("Connect", ACCENT_TEAL);
        connectButton.setToolTipText("Connect to an existing host on LAN");
        connectButton.addActionListener(e -> handleConnect());
        buttonsRow.add(connectButton);

        disconnectButton = createButton("Disconnect / Stop", ACCENT_RED);
        disconnectButton.setEnabled(false);
        disconnectButton.addActionListener(e -> handleDisconnect());
        buttonsRow.add(disconnectButton);

        connectionPanel.add(buttonsRow, gbc);

        // Row 3: Live Status Indicator
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 6;
        statusLabel = new JLabel("Status: Disconnected. Ready to host or connect.");
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusLabel.setForeground(ACCENT_TEAL);
        connectionPanel.add(statusLabel, gbc);

        topContainer.add(connectionPanel, BorderLayout.CENTER);
        rootPanel.add(topContainer, BorderLayout.NORTH);

        // 2. Center Panel: Split into Left (Send) and Right (Receive)
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        centerPanel.setBackground(BG_DARK);

        // Left Card: Send Clipboard / Text
        JPanel sendPanel = new JPanel(new BorderLayout(8, 8));
        sendPanel.setBackground(PANEL_BG);
        sendPanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 10, 10, 10)));

        JLabel sendTitle = new JLabel("Clipboard / Text Preview (To Send):");
        sendTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendTitle.setForeground(TEXT_MAIN);
        sendPanel.add(sendTitle, BorderLayout.NORTH);

        sendTextArea = createTextArea(8, 25);
        sendTextArea.setToolTipText("Type here or click 'Paste from Clipboard' to preview text.");
        JScrollPane sendScroll = new JScrollPane(sendTextArea);
        sendScroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        sendPanel.add(sendScroll, BorderLayout.CENTER);

        JPanel sendButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        sendButtonsPanel.setBackground(PANEL_BG);

        pasteClipboardButton = createButton("Paste from Clipboard", ACCENT_GRAY);
        pasteClipboardButton.addActionListener(e -> handlePasteFromClipboard());
        sendButtonsPanel.add(pasteClipboardButton);

        sendButton = createButton("Send Clipboard", ACCENT_TEAL);
        sendButton.setEnabled(false); // Disabled until connected
        sendButton.addActionListener(e -> handleSendClipboard());
        sendButtonsPanel.add(sendButton);

        clearSendButton = createButton("Clear", ACCENT_GRAY);
        clearSendButton.addActionListener(e -> sendTextArea.setText(""));
        sendButtonsPanel.add(clearSendButton);

        sendPanel.add(sendButtonsPanel, BorderLayout.SOUTH);
        centerPanel.add(sendPanel);

        // Right Card: Received Messages / Shared Clipboards
        JPanel receivePanel = new JPanel(new BorderLayout(8, 8));
        receivePanel.setBackground(PANEL_BG);
        receivePanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 10, 10, 10)));

        JLabel receiveTitle = new JLabel("Received Messages / Clipboards:");
        receiveTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        receiveTitle.setForeground(TEXT_MAIN);
        receivePanel.add(receiveTitle, BorderLayout.NORTH);

        receivedTextArea = createTextArea(8, 25);
        receivedTextArea.setEditable(false);
        JScrollPane receiveScroll = new JScrollPane(receivedTextArea);
        receiveScroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        receivePanel.add(receiveScroll, BorderLayout.CENTER);

        JPanel receiveButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        receiveButtonsPanel.setBackground(PANEL_BG);

        copyReceivedButton = createButton("Copy Received Text", ACCENT_TEAL);
        copyReceivedButton.setToolTipText("Copy latest received message to your system clipboard");
        copyReceivedButton.addActionListener(e -> handleCopyReceivedToClipboard());
        receiveButtonsPanel.add(copyReceivedButton);

        clearReceivedButton = createButton("Clear View", ACCENT_GRAY);
        clearReceivedButton.addActionListener(e -> receivedTextArea.setText(""));
        receiveButtonsPanel.add(clearReceivedButton);

        receivePanel.add(receiveButtonsPanel, BorderLayout.SOUTH);
        centerPanel.add(receivePanel);

        rootPanel.add(centerPanel, BorderLayout.CENTER);

        // 3. Bottom Panel: History & Status Tools
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        bottomPanel.setBackground(BG_DARK);

        viewHistoryButton = createButton("View Full History", ACCENT_GRAY);
        viewHistoryButton.addActionListener(e -> handleViewHistory());
        bottomPanel.add(viewHistoryButton);

        clearHistoryButton = createButton("Clear History File", ACCENT_GRAY);
        clearHistoryButton.addActionListener(e -> handleClearHistory());
        bottomPanel.add(clearHistoryButton);

        rootPanel.add(bottomPanel, BorderLayout.SOUTH);
    }

    // ==========================================
    // Event Handlers for Buttons
    // ==========================================

    /**
     * Starts the Server and connects local client as host.
     */
    private void handleStartServer() {
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your username first.", "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1024 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Port must be a valid number between 1024 and 65535.", "Invalid Port",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        updateStatus("Starting server on port " + port + "...", new Color(230, 180, 80));

        // Start server in background
        server = new Server(port, this);
        server.start();

        // Connect this host as a client so it can also send and receive
        client = new Client(this);
        client.connect("127.0.0.1", port, username);

        isHosting = true;
        setConnectionState(true);
    }

    /**
     * Connects as a client to an existing server IP.
     */
    private void handleConnect() {
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your username first.", "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String ip = ipField.getText().trim();
        if (ip.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the Server's IP address.", "Input Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1024 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Port must be a valid number between 1024 and 65535.", "Invalid Port",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        updateStatus("Connecting to " + ip + ":" + port + "...", new Color(230, 180, 80));

        isHosting = false;
        client = new Client(this);
        client.connect(ip, port, username);

        setConnectionState(true);
    }

    /**
     * Disconnects from server or stops hosting.
     */
    private void handleDisconnect() {
        if (client != null) {
            client.disconnect();
            client = null;
        }

        if (server != null) {
            server.stop();
            server = null;
        }

        isHosting = false;
        setConnectionState(false);
        updateStatus("Disconnected.", new Color(218, 54, 51));
    }

    /**
     * Pastes text from the operating system's clipboard into the preview box.
     */
    private void handlePasteFromClipboard() {
        String clipboardText = getSystemClipboardText();
        if (clipboardText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "System clipboard is empty or does not contain text.", "Clipboard Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        sendTextArea.setText(clipboardText);
        updateStatus("Pasted text from system clipboard.", new Color(100, 200, 100));
    }

    /**
     * Sends the text from preview area (or directly from clipboard if preview is
     * empty).
     */
    private void handleSendClipboard() {
        String textToSend = sendTextArea.getText().trim();

        // If preview area is empty, attempt to read directly from system clipboard
        if (textToSend.isEmpty()) {
            textToSend = getSystemClipboardText().trim();
            if (!textToSend.isEmpty()) {
                sendTextArea.setText(textToSend);
            }
        }

        if (textToSend.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nothing to send! Type text or copy something to your clipboard.",
                    "Empty Message", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (client != null && client.isConnected()) {
            boolean success = client.sendClipboardText(textToSend);
            if (success) {
                String timestamp = getTimestamp();
                String logEntry = "[" + timestamp + "] [SENT by You]:\n" + textToSend + "\n";

                appendReceivedLog(logEntry);
                saveToHistoryFile(logEntry);

                updateStatus("Clipboard text sent successfully!", new Color(75, 185, 100));
            }
        } else {
            JOptionPane.showMessageDialog(this, "Not connected to any server.", "Connection Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Copies the received text into the user's operating system clipboard.
     */
    private void handleCopyReceivedToClipboard() {
        // If user highlighted specific text, copy that; otherwise copy latest received
        // text
        String textToCopy = receivedTextArea.getSelectedText();
        if (textToCopy == null || textToCopy.trim().isEmpty()) {
            textToCopy = latestReceivedText;
        }

        if (textToCopy == null || textToCopy.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "No received text available to copy yet.", "Clipboard Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        boolean success = setSystemClipboardText(textToCopy);
        if (success) {
            updateStatus("Copied to your system clipboard!", new Color(75, 185, 100));
            JOptionPane.showMessageDialog(this,
                    "Text copied to your system clipboard! You can now paste (Ctrl+V) anywhere.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Failed to copy to clipboard.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Displays the contents of the history.txt file in a clean modal dialog.
     */
    private void handleViewHistory() {
        File file = new File(HISTORY_FILE);
        if (!file.exists() || file.length() == 0) {
            JOptionPane.showMessageDialog(this, "No message history found yet. Send or receive messages first.",
                    "Message History", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error reading history file: " + e.getMessage(), "File Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Show history in a dialog with a scrollable text area
        JTextArea historyArea = createTextArea(18, 50);
        historyArea.setText(content.toString());
        historyArea.setEditable(false);
        historyArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(historyArea);
        scrollPane.setPreferredSize(new Dimension(550, 400));

        JOptionPane.showMessageDialog(this, scrollPane, "Message History (history.txt)", JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Clears the history.txt file with confirmation.
     */
    private void handleClearHistory() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to clear the entire message history file?",
                "Confirm Clear History",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            File file = new File(HISTORY_FILE);
            if (file.exists()) {
                if (file.delete()) {
                    updateStatus("History file cleared.", TEXT_MAIN);
                    JOptionPane.showMessageDialog(this, "History cleared successfully.", "History Cleared",
                            JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Could not delete history file.", "File Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "History is already empty.", "History Info",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    // ==========================================
    // System Clipboard Operations (AWT)
    // ==========================================

    /**
     * Reads plain text from the system clipboard.
     */
    private String getSystemClipboardText() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            Transferable contents = clipboard.getContents(null);
            if (contents != null && contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                return (String) contents.getTransferData(DataFlavor.stringFlavor);
            }
        } catch (Exception ex) {
            System.err.println("Clipboard read error: " + ex.getMessage());
        }
        return "";
    }

    /**
     * Copies plain text to the system clipboard.
     */
    private boolean setSystemClipboardText(String text) {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            StringSelection selection = new StringSelection(text);
            clipboard.setContents(selection, null);
            return true;
        } catch (Exception ex) {
            System.err.println("Clipboard write error: " + ex.getMessage());
            return false;
        }
    }

    // ==========================================
    // File I/O for History Logging
    // ==========================================

    /**
     * Appends an entry into the history.txt file.
     */
    private synchronized void saveToHistoryFile(String entry) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(HISTORY_FILE, true))) {
            writer.write(entry);
            writer.write("--------------------------------------------------\n");
        } catch (IOException e) {
            System.err.println("Failed to save history: " + e.getMessage());
        }
    }

    // ==========================================
    // UI Helpers & State Updates
    // ==========================================

    /**
     * Updates the status banner label safely on the Swing Event Dispatch Thread.
     */
    private void updateStatus(String message, Color color) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("Status: " + message);
            statusLabel.setForeground(color);
        });
    }

    /**
     * Appends a log entry to the received text box.
     */
    private void appendReceivedLog(String text) {
        SwingUtilities.invokeLater(() -> {
            receivedTextArea.append(text + "\n");
            receivedTextArea.setCaretPosition(receivedTextArea.getDocument().getLength());
        });
    }

    /**
     * Toggles GUI inputs based on whether the app is connected.
     */
    private void setConnectionState(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            startServerButton.setEnabled(!connected);
            connectButton.setEnabled(!connected);
            disconnectButton.setEnabled(connected);
            sendButton.setEnabled(connected);

            usernameField.setEnabled(!connected);
            ipField.setEnabled(!connected);
            portField.setEnabled(!connected);
        });
    }

    private String getTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    // ==========================================
    // Callbacks from Server.ServerEventListener
    // ==========================================

    @Override
    public void onServerStarted(int port) {
        updateStatus("Server active on port " + port + ". Waiting for LAN connections...", new Color(75, 185, 100));
    }

    @Override
    public void onServerStopped() {
        updateStatus("Server stopped.", TEXT_MUTED);
    }

    @Override
    public void onClientConnected(String username, int totalClients) {
        String note = "[SERVER] '" + username + "' connected. (Total active: " + totalClients + ")";
        appendReceivedLog(note);
        saveToHistoryFile("[" + getTimestamp() + "] " + note + "\n");
    }

    @Override
    public void onClientDisconnected(String username, int totalClients) {
        String note = "[SERVER] '" + username + "' disconnected. (Total active: " + totalClients + ")";
        appendReceivedLog(note);
        saveToHistoryFile("[" + getTimestamp() + "] " + note + "\n");
    }

    @Override
    public void onServerError(String errorMessage) {
        updateStatus(errorMessage, ACCENT_RED);
    }

    // ==========================================
    // Callbacks from Client.ClientEventListener
    // ==========================================

    @Override
    public void onConnected(String serverAddress) {
        updateStatus("Connected to " + serverAddress + (isHosting ? " (Host Mode)" : ""), new Color(75, 185, 100));
        setConnectionState(true);
    }

    @Override
    public void onMessageReceived(String sender, String message) {
        // If the sender is this user, don't duplicate on the receive view
        if (client != null && sender.equals(client.getUsername())) {
            return;
        }

        latestReceivedText = message;
        String timestamp = getTimestamp();
        String logEntry = "[" + timestamp + "] [RECEIVED from " + sender + "]:\n" + message + "\n";

        appendReceivedLog(logEntry);
        saveToHistoryFile(logEntry);

        updateStatus("New clipboard text received from " + sender + "!", new Color(100, 200, 255));
    }

    @Override
    public void onNotificationReceived(String notification) {
        appendReceivedLog("[INFO] " + notification);
    }

    @Override
    public void onDisconnected(String reason) {
        updateStatus(reason, ACCENT_RED);
        setConnectionState(false);
    }

    @Override
    public void onError(String errorMessage) {
        updateStatus(errorMessage, ACCENT_RED);
        setConnectionState(false);
    }

    // ==========================================
    // UI Styling Factory Helpers
    // ==========================================

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(TEXT_MAIN);
        return label;
    }

    private JTextField createTextField(String text, int columns) {
        JTextField field = new JTextField(text, columns);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_MAIN);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(4, 6, 4, 6)));
        return field;
    }

    private JTextArea createTextArea(int rows, int cols) {
        JTextArea area = new JTextArea(rows, cols);
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setBackground(INPUT_BG);
        area.setForeground(TEXT_MAIN);
        area.setCaretColor(Color.WHITE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(6, 6, 6, 6));
        return area;
    }

    private JButton createButton(String text, Color bg) {
        // If button background is light teal, use dark text for high contrast;
        // otherwise white
        Color fg = (bg.equals(ACCENT_TEAL)) ? new Color(24, 28, 35) : Color.WHITE;
        return createButton(text, bg, fg);
    }

    private JButton createButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(bg.darker(), 1),
                new EmptyBorder(6, 12, 6, 12)));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Loads the window icon from assets/icon.png and sets multi-resolution
     * icons on the JFrame so the icon remains in full HD across all display
     * scalings.
     */
    private void loadAndSetWindowIcon() {
        try {
            BufferedImage iconImg = null;
            File file = new File("assets/icon.png");
            if (file.exists()) {
                iconImg = ImageIO.read(file);
            } else {
                java.net.URL url = getClass().getResource("/assets/icon.png");
                if (url != null) {
                    iconImg = ImageIO.read(url);
                }
            }

            if (iconImg != null) {
                List<Image> icons = new ArrayList<>();
                int[] sizes = { 16, 24, 32, 48, 64, 128, 256, 512 };
                for (int s : sizes) {
                    if (s <= iconImg.getWidth()) {
                        icons.add(iconImg.getScaledInstance(s, s, Image.SCALE_SMOOTH));
                    }
                }
                icons.add(iconImg);
                setIconImages(icons);
            }
        } catch (Exception e) {
            System.err.println("Could not load window icon: " + e.getMessage());
        }
    }

    /**
     * Loads logo.png and automatically trims empty canvas padding
     * to keep the actual branding content sharp, prominent, and in full HD.
     */
    private BufferedImage loadHDLogo() {
        try {
            BufferedImage raw = null;
            File file = new File("assets/logo.png");
            if (file.exists()) {
                raw = ImageIO.read(file);
            } else {
                java.net.URL url = getClass().getResource("/assets/logo.png");
                if (url != null) {
                    raw = ImageIO.read(url);
                }
            }

            if (raw != null) {
                return cropToContent(raw);
            }
        } catch (Exception e) {
            System.err.println("Could not load HD logo: " + e.getMessage());
        }
        return null;
    }

    /**
     * Crops surrounding empty background canvas from the image
     * so the text and glyphs occupy the full display height.
     */
    private static BufferedImage cropToContent(BufferedImage src) {
        if (src == null)
            return null;
        int width = src.getWidth();
        int height = src.getHeight();
        int bgColor = src.getRGB(0, 0);

        int minX = width, maxX = 0, minY = height, maxY = 0;
        int bgR = (bgColor >> 16) & 0xFF;
        int bgG = (bgColor >> 8) & 0xFF;
        int bgB = bgColor & 0xFF;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (Math.abs(r - bgR) > 10 || Math.abs(g - bgG) > 10 || Math.abs(b - bgB) > 10) {
                    if (x < minX)
                        minX = x;
                    if (x > maxX)
                        maxX = x;
                    if (y < minY)
                        minY = y;
                    if (y > maxY)
                        maxY = y;
                }
            }
        }

        if (minX >= maxX || minY >= maxY) {
            return src;
        }

        int padX = Math.min(8, minX);
        int padY = Math.min(4, minY);
        minX = Math.max(0, minX - padX);
        minY = Math.max(0, minY - padY);
        maxX = Math.min(width - 1, maxX + padX);
        maxY = Math.min(height - 1, maxY + padY);

        return src.getSubimage(minX, minY, (maxX - minX + 1), (maxY - minY + 1));
    }

    /**
     * High-Definition Logo Component.
     * Renders high-resolution raster source directly using Graphics2D bicubic
     * interpolation
     * for crisp, vector-like quality on all display scalings (100%, 125%, 150%,
     * 200%).
     */
    private static class HDLogoComponent extends JComponent {
        private static final long serialVersionUID = 1L;
        private final BufferedImage image;
        private final int targetWidth;
        private final int targetHeight;

        public HDLogoComponent(BufferedImage image, int targetHeight) {
            this.image = image;
            this.targetHeight = targetHeight;
            if (image != null && image.getHeight() > 0) {
                double ratio = (double) image.getWidth() / image.getHeight();
                this.targetWidth = (int) Math.round(targetHeight * ratio);
            } else {
                this.targetWidth = targetHeight * 3;
            }
            Dimension dim = new Dimension(targetWidth, targetHeight);
            setPreferredSize(dim);
            setMinimumSize(dim);
            setMaximumSize(dim);
            setSize(dim);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null)
                return;
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                    RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2d.drawImage(image, 0, 0, getWidth(), getHeight(), null);
            g2d.dispose();
        }
    }

    /**
     * Application Entry Point.
     */
    public static void main(String[] args) {
        // Set cross-platform look and feel for uniform dark styling
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Launch GUI on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            Main app = new Main();
            app.setVisible(true);
        });
    }
}
