package com.securelocker.service;

import com.securelocker.model.IntruderImage;
import com.securelocker.model.User;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;
import org.bytedeco.javacpp.Loader;
import org.bytedeco.opencv.global.opencv_core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service for webcam-related operations using JavaCV.
 */
public class WebcamService {
    private FrameGrabber grabber;
    private final DatabaseService databaseService;
    private boolean webcamEnabled = true;
    private static final String INTRUDER_DIR = System.getProperty("user.home") + "/.securelocker/intruders/";
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    
    public WebcamService(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }
    
    /**
     * Initializes the webcam.
     *
     * @return true if webcam initialized successfully, false otherwise
     */
    public boolean initializeWebcam() {
        try {
            if (grabber == null) {
                System.out.println("Initializing webcam with JavaCV...");
                
                // Load OpenCV through JavaCV's Loader
                try {
                    // Pre-load required native libraries
                    Loader.load(org.bytedeco.opencv.global.opencv_core.class);
                    System.out.println("OpenCV core loaded successfully");
                } catch (Exception e) {
                    System.err.println("Warning: Could not preload OpenCV core: " + e.getMessage());
                    // Continue anyway, OpenCVFrameGrabber might still work
                }
                
                // Initialize the frame grabber with device index 0 (default camera)
                grabber = new OpenCVFrameGrabber(0);
                
                // Set some useful parameters
                grabber.setImageWidth(640);
                grabber.setImageHeight(480);
                
                // Start the grabber
                System.out.println("Starting webcam grabber...");
                grabber.start();
                System.out.println("Webcam grabber started successfully");
                
                return true;
            }
            return true; // If grabber already exists, assume it's started
        } catch (FrameGrabber.Exception e) {
            System.err.println("Error initializing webcam: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (Exception e) {
            System.err.println("Unexpected error initializing webcam: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Captures an image from the webcam when an intrusion is detected.
     *
     * @param user The user who experienced the intrusion
     * @param reason The reason for capturing (e.g., failed login attempt)
     * @return The IntruderImage if captured successfully, null otherwise
     */
    public IntruderImage captureIntruderImage(User user, String reason) {
        // Skip if webcam is disabled for this user or globally
        if (!webcamEnabled || !user.isWebcamEnabled()) {
            System.out.println("Webcam is disabled, skipping capture");
            return null;
        }
        
        // Initialize webcam if not already initialized
        if (grabber == null && !initializeWebcam()) {
            System.out.println("Failed to initialize webcam");
            return null;
        }
        
        // Create a fallback image if webcam capture fails
        IntruderImage fallbackImage = null;
        
        try {
            System.out.println("Attempting to capture intruder image...");
            
            // Create user-specific directory if it doesn't exist
            File userDir = new File(INTRUDER_DIR + user.getId());
            if (!userDir.exists()) {
                boolean created = userDir.mkdirs();
                System.out.println("Created user directory for intruder images: " + created);
            }
            
            // Generate filename with timestamp
            String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP_FORMAT);
            String fileName = "intruder_" + timestamp + ".jpg";
            String filePath = userDir.getPath() + "/" + fileName;
            
            // Capture image - try up to 3 times
            Frame frame = null;
            for (int attempt = 0; attempt < 3 && frame == null; attempt++) {
                try {
                    System.out.println("Grabbing frame from webcam (attempt " + (attempt + 1) + ")...");
                    frame = grabber.grab();
                    if (frame == null && attempt < 2) {
                        System.out.println("Failed to grab frame, trying again...");
                        Thread.sleep(500); // Short delay before retry
                    }
                } catch (Exception e) {
                    System.err.println("Error during frame grab attempt " + (attempt + 1) + ": " + e.getMessage());
                    if (attempt < 2) {
                        Thread.sleep(500); // Short delay before retry
                    }
                }
            }
            
            if (frame != null) {
                // Convert to BufferedImage and save
                System.out.println("Converting frame to image...");
                Java2DFrameConverter converter = new Java2DFrameConverter();
                BufferedImage bufferedImage = converter.convert(frame);
                
                if (bufferedImage != null) {
                    System.out.println("Writing image to file: " + filePath);
                    File outputFile = new File(filePath);
                    ImageIO.write(bufferedImage, "jpg", outputFile);
                    
                    // Create IntruderImage record
                    IntruderImage intruderImage = new IntruderImage(user.getId(), reason, filePath);
                    
                    // Save to database
                    int id = databaseService.addIntruderImage(intruderImage);
                    if (id > 0) {
                        intruderImage.setId(id);
                        System.out.println("Image captured and saved: " + filePath);
                        return intruderImage;
                    } else {
                        System.err.println("Failed to save intruder image to database");
                    }
                } else {
                    System.err.println("Frame conversion resulted in null BufferedImage");
                }
            } else {
                System.err.println("Failed to grab frame from webcam after multiple attempts");
            }
        } catch (FrameGrabber.Exception e) {
            System.err.println("Error capturing intruder image: " + e.getMessage());
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("Error saving intruder image: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error in webcam capture: " + e.getMessage());
            e.printStackTrace();
        }
        
        // If we've reached here, the webcam capture failed
        System.out.println("Using fallback for failed webcam capture");
        
        // Create a database record even if image capture failed
        if (fallbackImage == null) {
            // Generate timestamp and path for record-keeping, even though no actual image was saved
            String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP_FORMAT);
            String fileName = "intruder_failed_" + timestamp + ".txt";
            String filePath = INTRUDER_DIR + user.getId() + "/" + fileName;
            
            // Create entry in database
            IntruderImage failedImage = new IntruderImage(user.getId(), 
                    reason + " (Note: Webcam capture failed)", filePath);
            
            int id = databaseService.addIntruderImage(failedImage);
            if (id > 0) {
                failedImage.setId(id);
                return failedImage;
            }
        }
        
        return null;
    }
    
    /**
     * Gets all intruder images for a user.
     *
     * @param user The user
     * @return List of IntruderImage objects
     */
    public List<IntruderImage> getIntruderImages(User user) {
        return databaseService.getIntruderImagesByUserId(user.getId());
    }
    
    /**
     * Clears all intruder images for a user.
     *
     * @param user The user
     * @return true if cleared successfully, false otherwise
     */
    public boolean clearIntruderImages(User user) {
        // Delete from database
        boolean dbDeleted = databaseService.clearIntruderImages(user.getId());
        
        // Delete image files
        File userDir = new File(INTRUDER_DIR + user.getId());
        if (userDir.exists() && userDir.isDirectory()) {
            File[] files = userDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    file.delete();
                }
            }
        }
        
        return dbDeleted;
    }
    
    /**
     * Checks if webcam detection is enabled.
     *
     * @return true if enabled, false otherwise
     */
    public boolean isWebcamEnabled() {
        return webcamEnabled;
    }
    
    /**
     * Sets webcam detection enabled or disabled.
     *
     * @param enabled true to enable, false to disable
     */
    public void setWebcamEnabled(boolean enabled) {
        this.webcamEnabled = enabled;
        
        // Initialize webcam if enabling
        if (enabled && grabber == null) {
            initializeWebcam();
        }
    }
    
    /**
     * Releases webcam resources.
     */
    public void releaseWebcam() {
        if (grabber != null) {
            System.out.println("Releasing webcam resources...");
            try {
                try {
                    System.out.println("Stopping webcam grabber...");
                    grabber.stop();
                    System.out.println("Webcam grabber stopped");
                } catch (FrameGrabber.Exception e) {
                    System.err.println("Error stopping grabber: " + e.getMessage());
                    // Continue with release anyway
                }
                
                try {
                    System.out.println("Releasing webcam grabber...");
                    grabber.release();
                    System.out.println("Webcam grabber released");
                } catch (FrameGrabber.Exception e) {
                    System.err.println("Error releasing grabber: " + e.getMessage());
                }
                
                grabber = null;
                System.out.println("Webcam resources fully released");
            } catch (Exception e) {
                System.err.println("Unexpected error during webcam release: " + e.getMessage());
                e.printStackTrace();
                // Ensure grabber is nulled even on error
                grabber = null;
            }
        } else {
            System.out.println("No webcam grabber to release");
        }
    }
}
