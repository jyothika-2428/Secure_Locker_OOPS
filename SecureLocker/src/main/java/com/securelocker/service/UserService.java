package com.securelocker.service;

import com.securelocker.model.User;
import com.securelocker.util.SecurityUtil;

import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;

/**
 * Service for user-related operations.
 */
public class UserService {
    private final DatabaseService databaseService;
    
    public UserService(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }
    
    /**
     * Creates a new user with full information.
     *
     * @param username The username
     * @param password The password
     * @param name The full name
     * @param email The email address
     * @return The new user if successful, null otherwise
     */
    public User createUser(String username, String password, String name, String email) {
        // Check if username already exists
        if (databaseService.getUserByUsername(username) != null) {
            return null;
        }
        
        try {
            // Generate salt and hash password
            String salt = SecurityUtil.generateSalt();
            String passwordHash = SecurityUtil.hashPassword(password, salt);
            
            // Create new user
            User user = new User(username, passwordHash, salt);
            user.setName(name);
            user.setEmail(email);
            
            // Add user to database
            int userId = databaseService.addUser(user);
            if (userId > 0) {
                user.setId(userId);
                return user;
            }
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("Error creating user: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Registers a new user with basic information.
     *
     * @param username The username
     * @param password The password
     * @return The new user if successful, null otherwise
     */
    public User registerUser(String username, String password) {
        return createUser(username, password, username, "");
    }
    
    /**
     * Gets a user by username.
     *
     * @param username The username
     * @return The user, or null if not found
     */
    public User getUserByUsername(String username) {
        return databaseService.getUserByUsername(username);
    }
    
    /**
     * Authenticates a user.
     *
     * @param username The username
     * @param password The password
     * @return The user if authentication is successful, null otherwise
     */
    public User authenticateUser(String username, String password) {
        // Get user from database
        User user = databaseService.getUserByUsername(username);
        
        if (user == null) {
            return null;
        }
        
        try {
            // Verify password
            boolean isValid = SecurityUtil.verifyPassword(password, user.getPasswordHash(), user.getSalt());
            
            if (isValid) {
                return user;
            }
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("Error authenticating user: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Updates user settings.
     *
     * @param user The user with updated settings
     * @return true if update successful, false otherwise
     */
    public boolean updateUserSettings(User user) {
        return databaseService.updateUserSettings(user);
    }
    
    /**
     * Gets the database service.
     *
     * @return The database service
     */
    public DatabaseService getDatabaseService() {
        return databaseService;
    }
}
