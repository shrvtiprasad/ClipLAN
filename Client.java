import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Client.java
 * Handles the client-side networking for ClipLAN.
 * 
 * Responsibilities:
 * 1. Connects to the Server using a Socket.
 * 2. Sends username upon successful connection.
 * 3. Listens continuously on a background thread for incoming messages and notifications.
 * 4. Provides methods to send clipboard text and disconnect cleanly.
 */
public class Client {

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    private String serverIp;
    private int serverPort;
    private String username;

    private volatile boolean isConnected = false;

    // Interface to communicate events back to the GUI
    public interface ClientEventListener {
        void onConnected(String serverAddress);
        void onMessageReceived(String sender, String message);
        void onNotificationReceived(String notification);
        void onDisconnected(String reason);
        void onError(String errorMessage);
    }

    private final ClientEventListener listener;

    public Client(ClientEventListener listener) {
        this.listener = listener;
    }

    /**
     * Connects to the server in a background thread to prevent GUI freezing.
     * 
     * @param ip Server IPv4 address
     * @param port Server port number
     * @param username User's chosen display name
     */
    public void connect(String ip, int port, String username) {
        if (isConnected) {
            return;
        }

        this.serverIp = ip;
        this.serverPort = port;
        this.username = username;

        Thread connectThread = new Thread(() -> {
            try {
                // Initialize socket with a 5-second timeout for connection
                socket = new Socket();
                socket.connect(new InetSocketAddress(serverIp, serverPort), 5000);

                // Set up data streams
                in = new DataInputStream(socket.getInputStream());
                out = new DataOutputStream(socket.getOutputStream());

                // Send username as the first handshake packet
                out.writeUTF(username);
                out.flush();

                isConnected = true;

                if (listener != null) {
                    listener.onConnected(serverIp + ":" + serverPort);
                }

                // Start listening for incoming packets from the server
                listenForMessages();

            } catch (IOException e) {
                disconnect();
                if (listener != null) {
                    listener.onError("Connection failed: " + e.getMessage());
                }
            }
        }, "Client-Connect-Thread");

        connectThread.start();
    }

    /**
     * Continuously reads incoming messages from the server.
     * Runs until disconnected or an error occurs.
     */
    private void listenForMessages() {
        try {
            while (isConnected) {
                // Read packet type: "MSG" or "INFO"
                String packetType = in.readUTF();

                if ("MSG".equals(packetType)) {
                    String sender = in.readUTF();
                    String text = in.readUTF();

                    if (listener != null) {
                        listener.onMessageReceived(sender, text);
                    }
                } else if ("INFO".equals(packetType)) {
                    String infoMessage = in.readUTF();

                    if (listener != null) {
                        listener.onNotificationReceived(infoMessage);
                    }
                }
            }
        } catch (IOException e) {
            if (isConnected) {
                disconnect();
                if (listener != null) {
                    listener.onDisconnected("Disconnected from server.");
                }
            }
        }
    }

    /**
     * Sends a clipboard text message to the server.
     * 
     * @param text The text to broadcast
     * @return true if sent successfully, false otherwise
     */
    public synchronized boolean sendClipboardText(String text) {
        if (!isConnected || out == null) {
            if (listener != null) {
                listener.onError("Cannot send: not connected to any server.");
            }
            return false;
        }

        try {
            out.writeUTF("MSG");
            out.writeUTF(text);
            out.flush();
            return true;
        } catch (IOException e) {
            disconnect();
            if (listener != null) {
                listener.onError("Failed to send text: " + e.getMessage());
            }
            return false;
        }
    }

    /**
     * Disconnects from the server and closes all resources.
     */
    public synchronized void disconnect() {
        if (!isConnected && socket == null) {
            return;
        }

        isConnected = false;

        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            // Ignore during cleanup
        } finally {
            socket = null;
            in = null;
            out = null;
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    public String getUsername() {
        return username;
    }
}
