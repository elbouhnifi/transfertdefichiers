package client;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.security.MessageDigest;

public class SecureFileClient {

    public static final String SECRET_KEY = "1234567890123456";

    public static void main(String[] args) {
        try {

            // ===== PARAMÈTRES À CHANGER SI BESOIN =====
            String serverIp = "127.0.0.1";
            int port = 5000;

            String login = "salma";
            String password = "1234";

            // ===FICHIERS À ENVOYER ===
            String[] filesToSend = {
                    "C:\\Users\\user\\Desktop\\Salma EL-BOUHNIFI.jpg",
                    "C:\\Users\\user\\Desktop\\hassnae ELKABIR .jpg"
            };

            // ===== CONNEXION AU SERVEUR =====
            Socket socket = new Socket(serverIp, port);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());


            out.writeUTF(login);
            out.writeUTF(password);
            out.flush();

            String authResp = in.readUTF();
            System.out.println("Server: " + authResp);

            if (!authResp.equals("AUTH_OK")) {
                System.out.println("Authentication failed.");
                socket.close();
                return;
            }


            out.writeInt(filesToSend.length);
            out.flush();


            for (String filePath : filesToSend) {


                byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));
                String filename = Paths.get(filePath).getFileName().toString();
                long filesize = fileBytes.length;

                // Calcul du hash
                String hash = sha256Hex(fileBytes);

                // Chiffrement AES
                byte[] encrypted = encryptAES(fileBytes, SECRET_KEY.getBytes());

                System.out.println("\nEnvoi du fichier : " + filename);


                out.writeUTF(filename);
                out.writeLong(filesize);
                out.writeUTF(hash);
                out.flush();

                String ready = in.readUTF();
                System.out.println("Server: " + ready);

                if (!ready.equals("READY_FOR_TRANSFER")) {
                    System.out.println("Server refused transfer.");
                    continue;
                }


                out.writeInt(encrypted.length);
                out.write(encrypted);
                out.flush();

                // Réponse finale pour le fichier
                String result = in.readUTF();
                System.out.println(filename + " -> " + result);
            }

            socket.close();
            System.out.println("\nTransfert terminé ✔");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    // ===== AES ENCRYPT =====
    private static byte[] encryptAES(byte[] data, byte[] keyBytes) throws Exception {
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return cipher.doFinal(data);
    }

    // ===== SHA-256 HASH =====
    private static String sha256Hex(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(data);

        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
