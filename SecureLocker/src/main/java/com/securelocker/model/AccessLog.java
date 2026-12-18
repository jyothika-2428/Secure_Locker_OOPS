package com.securelocker.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents an access log entry for a locker.
 */
public class AccessLog implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    private int id;
    private int lockerId;
    private String action;
    private LocalDateTime timestamp;
    
    /**
     * Default constructor.
     */
    public AccessLog() {
        this.timestamp = LocalDateTime.now();
    }
    
    /**
     * Creates a new access log entry.
     *
     * @param lockerId The locker ID
     * @param action The action performed
     */
    public AccessLog(int lockerId, String action) {
        this();
        this.lockerId = lockerId;
        this.action = action;
    }
    
    /**
     * Creates a new access log entry with specified timestamp.
     *
     * @param lockerId The locker ID
     * @param action The action performed
     * @param timestamp The timestamp
     */
    public AccessLog(int lockerId, String action, LocalDateTime timestamp) {
        this.lockerId = lockerId;
        this.action = action;
        this.timestamp = timestamp;
    }
    
    // Getters and setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public int getLockerId() {
        return lockerId;
    }
    
    public void setLockerId(int lockerId) {
        this.lockerId = lockerId;
    }
    
    public String getAction() {
        return action;
    }
    
    public void setAction(String action) {
        this.action = action;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
    
    /**
     * Gets the timestamp date for database operations.
     * 
     * @return The timestamp date
     */
    public LocalDateTime getTimestampDate() {
        return timestamp;
    }
    
    /**
     * Gets the formatted timestamp.
     *
     * @return The formatted timestamp
     */
    public String getFormattedTimestamp() {
        return timestamp.format(TIMESTAMP_FORMAT);
    }
    
    @Override
    public String toString() {
        return String.format("[%s] %s", getFormattedTimestamp(), action);
    }
}