import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Multithreaded Chat Server
 * - Accepts client connections on a TCP port
 * - Each client handled by a ClientHandler thread
 * - Broadcasts messages to all connected clients
 */
public class ChatServer {
    private static final int PORT = 12345;
    // Thread-safe list using synchronized blocks
    private static final List<ClientHandler> clients = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("Chat server starting on port " + PORT + "...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New connection from " + clientSocket.getRemoteSocketAddress());
                ClientHandler handler = new ClientHandler(clientSocket);
                synchronized (clients) {
                    clients.add(handler);
                }
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    // Broadcast a message to all clients
    public static void broadcast(String message, ClientHandler sender) {
        synchronized (clients) {
            Iterator<ClientHandler> it = clients.iterator();
            while (it.hasNext()) {
                ClientHandler client = it.next();
                if (!client.isAlive()) {
                    // Clean up dead clients
                    it.remove();
                    continue;
                }
                // Optionally skip the sender if you don't want echo back
                client.sendMessage(message);
            }
        }
    }

    // Remove a client (called when a client disconnects)
    public static void removeClient(ClientHandler client) {
        synchronized (clients) {
            clients.remove(client);
        }
        System.out.println("Removed client: " + client.getUserName());
    }
}

class ClientHandler implements Runnable {
    private final Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String userName;
    private volatile boolean alive = true;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public boolean isAlive() {
        return alive;
    }

    public String getUserName() {
        return userName;
    }

    // Send a message to this client
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    @Override
    public void run() {
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // First message from client should be the user name
            out.println("ENTER_NAME"); // prompt client to send name
            userName = in.readLine();
            if (userName == null || userName.trim().isEmpty()) {
                userName = "Anonymous-" + socket.getPort();
            }
            System.out.println(userName + " joined the chat.");
            ChatServer.broadcast(">> " + userName + " has joined the chat.", this);

            // Read messages from client and broadcast
            String message;
            while ((message = in.readLine()) != null) {
                message = message.trim();
                if (message.equalsIgnoreCase("/exit") || message.equalsIgnoreCase("quit")) {
                    break;
                }
                if (!message.isEmpty()) {
                    String formatted = String.format("[%s]: %s", userName, message);
                    System.out.println("Broadcasting: " + formatted);
                    ChatServer.broadcast(formatted, this);
                }
            }
        } catch (IOException e) {
            System.err.println("Connection with " + userName + " lost: " + e.getMessage());
        } finally {
            alive = false;
            ChatServer.removeClient(this);
            ChatServer.broadcast(">> " + userName + " has left the chat.", this);
            closeResources();
        }
    }

    private void closeResources() {
        try { if (in != null) in.close(); } catch (IOException ignored) {}
        if (out != null) out.close();
        try { if (socket != null && !socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }
}
