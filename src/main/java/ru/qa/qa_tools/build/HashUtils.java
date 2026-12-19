package ru.qa.qa_tools.build;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class HashUtils {

    public static final int DEFAULT_BLOCK_SIZE = 64 * 1024;

    private HashUtils() { }

    public static String sha256(Path file, int blockSize) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[blockSize];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 не поддерживается JVM", e);
        }
    }

    public static String sha256(Path file) throws IOException {
        return sha256(file, DEFAULT_BLOCK_SIZE);
    }
}
