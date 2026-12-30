package it.unibg.smartrescue.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Classe di utilità per il calcolo dell'hash SHA-256 delle password (NFR.8).
 * Isolata in un package 'util' indipendente per prevenire dipendenze circolari (ADP).
 */
public final class PasswordUtil {

    private PasswordUtil() {
        // Costruttore privato per utility class
    }

    public static String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("La password non può essere nulla");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 non disponibile", e);
        }
    }
}