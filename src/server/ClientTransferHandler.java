package server;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Map;

public class ClientTransferHandler implements Runnable {
    private final Socket socket;
    private final Map<String, String> users;
    private final String secretKey;
    private final File uploadDir;

    public ClientTransferHandler(Socket socket, Map<String, String> users, String secretKey, File uploadDir) {
        this.socket = socket;
        this.users = users;
        this.secretKey = secretKey;
        this.uploadDir = uploadDir;
    }

    @Override
    public void run() {

        try (DataInputStream in = new DataInputStream(socket.getInputStream());
             DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            // === PHASE 1 : AUTHENTICATION ===
            String login = in.readUTF();
            String password = in.readUTF();

            if (!users.containsKey(login) || !users.get(login).equals(password)) {
                out.writeUTF("AUTH_FAIL");
                out.flush();
                return;
            }

            out.writeUTF("AUTH_OK");
            out.flush();


            // === PHASE 2 : RECEIVE NUMBER OF FILES ===
            int fileCount = in.readInt();
            System.out.println("Client will send " + fileCount + " files.");


            // === PHASE 3 : RECEIVE FILES IN LOOP ===
            for (int i = 0; i < fileCount; i++) {

                // --- NEGOTIATION ---
                String filename = in.readUTF();
                long filesize = in.readLong();
                String expectedHash = in.readUTF();

                out.writeUTF("READY_FOR_TRANSFER");
                out.flush();

                // --- RECEIVE ENCRYPTED BYTES ---
                int encLen = in.readInt();
                byte[] encBytes = new byte[encLen];
                in.readFully(encBytes);

                // --- DECRYPT ---
                byte[] plainBytes = decryptAES(encBytes, secretKey.getBytes());

                // --- SAVE FILE ---
                Path outPath = Paths.get(uploadDir.getAbsolutePath(), filename);
                Files.write(outPath, plainBytes);

                // --- VERIFY HASH ---
                String receivedHash = sha256Hex(plainBytes);

                if (receivedHash.equalsIgnoreCase(expectedHash)) {
                    out.writeUTF("TRANSFER_SUCCESS");
                } else {
                    out.writeUTF("TRANSFER_FAIL");
                }

                out.flush();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ===== AES DECRYPT =====
    private static byte[] decryptAES(byte[] data, byte[] keyBytes) throws Exception {
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key);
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
