package com.securelocker.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a user in the system.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private int id;
    private String username;
    private String passwordHash;
    private String salt;
    private String name;
    private String email;
    private List<Locker> lockers;
    private boolean webcamEnabled;
    private int autoLockMinutes;
    
    public User() {
        this.lockers = new ArrayList<>();
        this.webcamEnabled = true;
        this.autoLockMinutes = 5; // Default auto-lock time is 5 minutes
    }
    
    public User(String username, String passwordHash, String salt) {
        this();
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.name = username; // Default name to username
        this.email = "";
    }
    
    // Getters and setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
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
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public List<Locker> getLockers() {
        return lockers;
    }
    
    public void setLockers(List<Locker> lockers) {
        this.lockers = lockers;
    }
    
    public void addLocker(Locker locker) {
        this.lockers.add(locker);
    }
    
    public boolean isWebcamEnabled() {
        return webcamEnabled;
    }
    
    public void setWebcamEnabled(boolean webcamEnabled) {
        this.webcamEnabled = webcamEnabled;
    }
    
    public int getAutoLockMinutes() {
        return autoLockMinutes;
    }
    
    public void setAutoLockMinutes(int autoLockMinutes) {
        this.autoLockMinutes = autoLockMinutes;
    }
}
