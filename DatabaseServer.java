import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;


public class DatabaseServer {

    // In DatabaseServer.java
    public static void main(String[] args) throws Exception {
        Util.reader("database.db"); // Load the database ONCE at the start

        int port = 6789;
        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Server is running and listening on port " + port);

        while (true) {
            Socket clientSocket = serverSocket.accept(); // Wait for a new client
            System.out.println("Client connected!");

            try {
                BufferedReader input = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                PrintWriter output = new PrintWriter(clientSocket.getOutputStream(), true);

                String command = input.readLine();
                System.out.println("Received command: " + command);

                String result = executeCommand(command);

                output.println(result);
                System.out.println("Sent result: " + result);

            } catch (Exception e) {
                System.out.println("Error handling client: " + e.getMessage());
            } finally {
                clientSocket.close(); // Close the connection TO THIS CLIENT
                System.out.println("Client disconnected. Waiting for next connection...");
            }
        }
    }

    public static String executeCommand(String command) throws Exception {
        String[] parts = command.split(" ");
        String result;

        switch (parts[0]) {
            case "insert":
                result = insert(parts); // 'insert' now returns a String
                break;
            case "select":
                result = select(parts); // 'select' now returns a String
                break;
            case "delete":
                result = delete(parts); // 'delete' now returns a String
                break;
            case "update":
                result = update(parts); // 'update' now returns a String
                break;
            case "exit":
                // The client will handle exit, the server just sees it as an unknown command
            default:
                result = "Invalid command!";
                break;
        }
        return result;
    }

    public static String select(String[] parts)
    {
        Util.lock.readLock().lock();
        try {

            if (parts.length == 1) {
                if (Util.Index.isEmpty()) {
                    System.out.println("0 rows");
                    return "\n";
                }
                StringBuilder res = new StringBuilder();
                for (Row row : Util.Index.values()) res.append(row.toString()).append("\n");
                return res.toString();
            }
            switch (parts[1]) {
                case "where": return where(parts);
                default: return ("Invalid operation");
            }
        }
        finally {
            Util.lock.readLock().unlock();
        }
    }

    public static String where(String[] parts)
    {
        switch(parts[2])
        {
            case "id":
            {
                switch (parts[3])
                {
                    case "=" :
                    {
                        if(Util.Index.containsKey(Integer.parseInt(parts[4])))return (Util.Index.get(Integer.parseInt(parts[4]))).toString();
                        else return ("Not Found");
                    }
                    case ">" :
                    {
                        StringBuilder res = new StringBuilder();
                        for(Row row : Util.Index.tailMap(Integer.parseInt(parts[4]),false).values() ) res.append(row.toString()).append("\n");
                        return res.toString();
                    }
                    case "<":
                    {
                        StringBuilder res = new StringBuilder();
                        for(Row row : Util.Index.headMap(Integer.parseInt(parts[4]),false).values()) res.append(row.toString()).append("\n");
                        return res.toString();
                    }
                    default: return ("Invalid symbol");
                }
            }
            default:
                return ("Invalid member");
        }
    }

    public static String insert(String[] parts)
    {
        Util.lock.writeLock().lock();
        try {

            if (parts.length != 4) {
                return ("Invalid arguments-> argumets should be of length 4");
            }
            int id;
            try {
                id = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ne) {
                return ("Id should be a number!!");
            }
            if (id < 0) {
                return ("Invalid id>0");
            }
            Row r = new Row(id, parts[2], parts[3]);
            Util.Index.put(r.id, r);
            try {
                Util.add("database.db");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return ("Executed");
        }
        finally {
            Util.lock.writeLock().unlock();
        }
    }


    public static String delete(String[] parts) throws Exception
    {
        Util.lock.writeLock().lock();
        try {
            switch (parts[1]) {
                case "where":
                {
                    switch (parts[2])
                    {
                        case "id":
                        {
                            switch (parts[3])
                            {
                                case "=":
                                    Util.Index.remove(Integer.parseInt(parts[4]));
                                    Util.add("database.db");
                                    break;

                                case ">":
                                    Util.Index.keySet().removeIf(i -> i > Integer.parseInt(parts[4]));
                                    Util.add("database.db");
                                    break;

                                case "<":
                                    Util.Index.keySet().removeIf(i -> i < Integer.parseInt(parts[4]));
                                    Util.add("database.db");
                                    break;

                                default:
                                    return ("Invalid symbol");
                            }
                            break;
                        }
                        default:
                            return ("Invalid member");
                    }
                }
            }
            return "Deleted";
        }
        finally {
            Util.lock.writeLock().unlock();
        }
    }

    public static String update(String[] parts) throws Exception {

        Util.lock.writeLock().lock();
        try {
            if (parts.length != 4) {
                return ("Invalid Arguments. Should be of the form: update <id> set <member>=<val> .");
            }
            if (!parts[2].equals("set")) {
                return ("Invalid Syntax. Missing 'set' keyword.");
            }

            int idToUpdate;
            try {
                idToUpdate = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                return ("Invalid id. Must be a number!");
            }
            Row rowToUpdate = Util.Index.get(idToUpdate);
            if (rowToUpdate == null) {
                return ("Id not found!!");
            }
            String[] mv = parts[3].split("=", 2);
            if (mv.length < 2) {
                return ("Invalid set clause. Should be in the form: name=value");
            }
            String column = mv[0];
            String value = mv[1];
            switch (column) {
                case "email": rowToUpdate.email = value;break;
                case "name":
                    rowToUpdate.name = value;
                    break;
                default: return ("Invalid column name: " + column);
            }

            Util.add("src/database.db");
            return ("Updated");
        }
        finally
        {
            Util.lock.writeLock().unlock();
        }
    }


}



