package com.example.certification_management.Utils;

import org.mindrot.jbcrypt.BCrypt;

/**
 * A utility class for hashing and verifying passwords using the jBCrypt library.
 */
public class PasswordHasher {

    /**
     * Hashes a plain-text password using BCrypt.
     * Example: hashPassword("password123") -> "$2a$10$..."
     *
     * @param plainTextPassword The password to hash.
     * @return The hashed password string.
     */
    public static String hashPassword(String plainTextPassword) {
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt());
    }

    /**
     * Verifies a plain-text password against a hashed one.
     *
     * @param plainTextPassword The plain-text password from user input.
     * @param hashedPassword The hashed password from the database.
     * @return True if the passwords match, false otherwise.
     */
    public static boolean verifyPassword(String plainTextPassword, String hashedPassword) {
        // Basic check to ensure the stored hash is a valid BCrypt hash before verifying.
        // This prevents crashes if the stored password is null or not hashed.
        if (hashedPassword == null || !hashedPassword.startsWith("$2a$")) {
            return false;
        }
        return BCrypt.checkpw(plainTextPassword, hashedPassword);
    }
}