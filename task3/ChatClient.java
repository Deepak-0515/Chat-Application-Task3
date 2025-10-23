import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Chat Client
 * - Connects to the ChatServer
 * - Sends username first, then messages
 * - Launches a reader thread to show messages from server
 * - Type "/exit" or "quit" to disconnect
 */
public class ChatClient {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;

    public static void main(String[] args) {
        System.out.println("Chat client starting. Connecting to " + SERVER_HOST + ":" + SERVER_PORT);
        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            // Wait for server prompt to enter name (server sends "ENTER_NAME")
            String serverLine = in.readLine();
            if ("ENTER_NAME".equals(serverLine)) {
                System.out.print("Enter your username: ");
                String name = scanner.nextLine().trim();
                if (name.isEmpty()) {
                    name = "Anonymous-" + socket.getLocalPort();
                }
                out.println(name);
            } else {
                // If server didn't prompt, still ask the user
                System.out.print("Enter your username: ");
                String name = scanner.nextLine().trim();
                if (name.isEmpty()) name = "Anonymous-" + socket.getLocalPort();
                out.println(name);
            }

            // Thread to read messages from server and print them
            Thread readerThread = new Thread(() -> {
                try {
                    String msgFromServer;
                    while ((msgFromServer = in.readLine()) != null) {
                        System.out.println(msgFromServer);
                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from server.");
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();

            // Main thread reads user input and sends to server
            System.out.println("You can now type messages. Type /exit or quit to leave.");
            while (true) {
                String userInput = scanner.nextLine();
                if (userInput == null) break;
                userInput = userInput.trim();
                out.println(userInput); // send to server
                if (userInput.equalsIgnoreCase("/exit") || userInput.equalsIgnoreCase("quit")) {
                    break;
                }
            }

            System.out.println("Exiting client...");

        } catch (IOException e) {
            System.err.println("Unable to connect to server: " + e.getMessage());
        }
    }
}
