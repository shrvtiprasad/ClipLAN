import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server.java
 * Handles the server-side networking for ClipLAN.
 * 
 * Responsibilities:
 * 1. Listens for incoming client connections using ServerSocket.
 * 2. Manages multiple connected clients simultaneously using multithreading.
 * 3. Broadcasts received messages and notifications to all connected clients.
 */
public class Server {

    // Network port on which the server will listen
    private final int port;

    // ServerSocket waits for requests to come in over the network
    private ServerSocket serverSocket;

    // Flag to control the server accept loop
    private volatile boolean isRunning = false;

    // Thread-safe list to hold all active client handlers
    private final List<ClientHandler> activeClients = new CopyOnWriteArrayList<>();

    // Optional listener interface for notifying the GUI about server events
    public interface ServerEventListener {
        void onServerStarted(int port);
        void onServerStopped();
        void onClientConnected(String username, int totalClients);
        void onClientDisconnected(String username, int totalClients);
        void onServerError(String errorMessage);
    }

    private ServerEventListener eventListener;

    /**
     * Constructor to initialize the server with a port.
     */
    public Server(int port, ServerEventListener listener) {
        this.port = port;
        this.eventListener = listener;
    }

    /**
     * Starts the server on a background thread so the GUI does not freeze.
     */
    public void start() {
        if (isRunning) {
            return;
        }

        isRunning = true;

        // Background thread to listen for incoming client connections
        Thread acceptThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                if (eventListener != null) {
                    eventListener.onServerStarted(port);
                }

                while (isRunning) {
                    // accept() blocks until a client connects
                    Socket socket = serverSocket.accept();

                    // Create and start a new handler thread for this client
                    ClientHandler handler = new ClientHandler(socket);
                    activeClients.add(handler);
                    new Thread(handler).start();
                }
            } catch (IOException e) {
                if (isRunning) {
                    if (eventListener != null) {
                        eventListener.onServerError("Server error: " + e.getMessage());
                    }
                }
            } finally {
                stop();
            }
        }, "Server-Accept-Thread");

        acceptThread.start();
    }

    /**
     * Stops the server, closes all client connections and the ServerSocket.
     */
    public void stop() {
        if (!isRunning && (serverSocket == null || serverSocket.isClosed())) {
            return;
        }

        isRunning = false;

        // Close all active client connections
        for (ClientHandler client : activeClients) {
            client.closeConnection();
        }
        activeClients.clear();

        // Close the server socket
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }

        if (eventListener != null) {
            eventListener.onServerStopped();
        }
    }

    /**
     * Broadcasts a message to all connected clients.
     * 
     * @param senderUsername The username of the sender
     * @param messageContent The actual clipboard text content
     */
    public void broadcastMessage(String senderUsername, String messageContent) {
        for (ClientHandler client : activeClients) {
            client.sendMessagePacket("MSG", senderUsername, messageContent);
        }
    }

    /**
     * Broadcasts a system notification to all connected clients.
     */
    public void broadcastNotification(String notificationText) {
        for (ClientHandler client : activeClients) {
            client.sendNotificationPacket(notificationText);
        }
    }

    public boolean isRunning() {
        return isRunning;
    }

    public int getConnectedClientCount() {
        return activeClients.size();
    }

    /**
     * Nested ClientHandler class.
     * Runs on its own thread for EACH connected client.
     */
    public class ClientHandler implements Runnable {
        private final Socket socket;
        private DataInputStream in;
        private DataOutputStream out;
        private String clientUsername = "Unknown";
        private boolean connected = true;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                // Initialize input and output streams
                in = new DataInputStream(socket.getInputStream());
                out = new DataOutputStream(socket.getOutputStream());

                // First transmission from client is their registered username
                clientUsername = in.readUTF();

                // Notify GUI
                if (eventListener != null) {
                    eventListener.onClientConnected(clientUsername, activeClients.size());
                }

                // Announce to all clients that someone joined
                broadcastNotification("'" + clientUsername + "' joined the clipboard room.");

                // Keep reading messages until client disconnects
                while (connected && isRunning) {
                    // Protocol: read packet type ("MSG" or "PING")
                    String packetType = in.readUTF();

                    if ("MSG".equals(packetType)) {
                        // Read message content
                        String text = in.readUTF();
                        // Broadcast to all clients
                        broadcastMessage(clientUsername, text);
                    }
                }
            } catch (IOException e) {
                // Client disconnected or connection lost
            } finally {
                closeConnection();
                activeClients.remove(this);

                if (eventListener != null) {
                    eventListener.onClientDisconnected(clientUsername, activeClients.size());
                }
                broadcastNotification("'" + clientUsername + "' left the clipboard room.");
            }
        }

        /**
         * Sends a clipboard message packet to this client.
         */
        public synchronized void sendMessagePacket(String type, String sender, String content) {
            try {
                if (out != null && connected) {
                    out.writeUTF(type);
                    out.writeUTF(sender);
                    out.writeUTF(content);
                    out.flush();
                }
            } catch (IOException e) {
                closeConnection();
            }
        }

        /**
         * Sends a system notification packet to this client.
         */
        public synchronized void sendNotificationPacket(String notice) {
            try {
                if (out != null && connected) {
                    out.writeUTF("INFO");
                    out.writeUTF(notice);
                    out.flush();
                }
            } catch (IOException e) {
                closeConnection();
            }
        }

        /**
         * Closes socket and streams cleanly.
         */
        public void closeConnection() {
            connected = false;
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException e) {
                // Ignore during shutdown
            }
        }
    }
}
