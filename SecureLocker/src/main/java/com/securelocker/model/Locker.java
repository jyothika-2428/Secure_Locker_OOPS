package com.securelocker.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Represents a secure storage locker.
 */
public class Locker implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private int id;
    private int userId;
    private String name;
    private String passwordHash;
    private String salt;
    private LocalDateTime createdAt;
    private LocalDateTime lastAccessed;
    
    public Locker() {
        this.createdAt = LocalDateTime.now();
        this.lastAccessed = LocalDateTime.now();
    }
    
    /**
     * Creates a new locker.
     *
     * @param userId The user ID
     * @param name The locker name
     * @param passwordHash The password hash
     * @param salt The salt used for hashing
     */
    public Locker(int userId, String name, String passwordHash, String salt) {
        this();
        this.userId = userId;
        this.name = name;
        this.passwordHash = passwordHash;
        this.salt = salt;
    }
    
    // Getters and setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public int getUserId() {
        return userId;
    }
    
    public void setUserId(int userId) {
        this.userId = userId;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getPasswordHash() {
        return passwordHash;
    }
    
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
    
    public String getSalt() {
        return salt;
    }
    
    public void setSalt(String salt) {
        this.salt = salt;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getLastAccessed() {
        return lastAccessed;
    }
    
    public void setLastAccessed(LocalDateTime lastAccessed) {
        this.lastAccessed = lastAccessed;
    }
    
    /**
     * Updates the last accessed timestamp.
     */
    public void updateLastAccessed() {
        this.lastAccessed = LocalDateTime.now();
    }
}