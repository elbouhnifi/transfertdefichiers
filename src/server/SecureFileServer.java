package server;

import java.io.*;
import java.net.*;
import java.util.*;

public class SecureFileServer {
    public static final int PORT = 5000;
    public static final String SECRET_KEY = "1234567890123456";

    static Map<String,String> users = new HashMap<>();
    static {
        users.put("salma","1234");
    }

    public static void main(String[] args) {
        System.out.println("SecureFileServer running on port " + PORT);

        File uploadDir = new File("uploads");
        if (!uploadDir.exists()) uploadDir.mkdirs();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("New connection: " + client.getInetAddress());
                new Thread(new ClientTransferHandler(client, users, SECRET_KEY, uploadDir)).start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

