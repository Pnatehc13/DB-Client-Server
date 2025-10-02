

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class DatabaseClient {

    public static void main(String[] args) {
        // --- The Connection Details ---
        // IMPORTANT: Replace this with your phone's actual IP address!
        String serverIp = "192.168.29.70";
        int port = 6789;

        Scanner userInput = new Scanner(System.in);
        System.out.println("Connected to ToyDB. Type 'exit' to quit.");

        // --- The Main Loop (Your original run() method) ---
        while (true) {
            System.out.print("db> ");
            String command = userInput.nextLine();

            // 1. Handle the 'exit' command locally.
            if ("exit".equalsIgnoreCase(command)) {
                break; // Exit the client loop.
            }

            // 2. For all other commands, talk to the server.
            try (Socket socket = new Socket(serverIp, port)) {
                // Tools to talk to the server
                PrintWriter output = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                // Send the command
                output.println(command);

                // --- CRITICAL: Read the multi-line response ---
                // The server might send back many lines (for a 'select').
                // We read in a loop until the server is done and closes the connection.
                String serverResponse;
                while ((serverResponse = input.readLine()) != null) {
                    System.out.println(serverResponse);
                }

            } catch (Exception e) {
                System.out.println("Error connecting to server: " + e.getMessage());
            }
        }

        System.out.println("Client shutting down.");
        userInput.close();
    }
}
