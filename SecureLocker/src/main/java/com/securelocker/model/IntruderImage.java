package com.securelocker.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents an intruder image captured by the webcam.
 */
public class IntruderImage implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    private int id;
    private int userId;
    private String reason;
    private String imagePath;
    private LocalDateTime capturedAt;
    
    public IntruderImage() {
        this.capturedAt = LocalDateTime.now();
    }
    
    /**
     * Creates a new intruder image.
     *
     * @param userId The user ID
     * @param reason The reason for capture
     * @param imagePath The path to the image file
     */
    public IntruderImage(int userId, String reason, String imagePath) {
        this();
        this.userId = userId;
        this.reason = reason;
        this.imagePath = imagePath;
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
    
    public String getReason() {
        return reason;
    }
    
    public void setReason(String reason) {
        this.reason = reason;
    }
    
    public String getImagePath() {
        return imagePath;
    }
    
    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }
    
    public LocalDateTime getCapturedAtDate() {
        return capturedAt;
    }
    
    public String getTimestamp() {
        return capturedAt.format(TIMESTAMP_FORMAT);
    }
    
    public void setCapturedAt(LocalDateTime capturedAt) {
        this.capturedAt = capturedAt;
    }
}