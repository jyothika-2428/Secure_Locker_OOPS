package com.securelocker;

import com.securelocker.service.ServiceRegistry;
import com.securelocker.ui.swing.SwingLoginView;

import javax.swing.*;
import java.io.File;

/**
 * Main class for the application.
 */
public class Main {
    
    /**
     * Main entry point.
     *
     * @param args Command line arguments
     */
    public static void main(String[] args) {
        System.out.println("Starting Secure Locker application...");
        
        // Create data directories if they don't exist
        createDataDirectories();
        
        // Set look and feel to system default
        try {
            System.out.println("Setting look and feel...");
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("Error setting look and feel: " + e.getMessage());
            e.printStackTrace();
        }
        
        // Initialize services
        System.out.println("Initializing services...");
        try {
            ServiceRegistry serviceRegistry = new ServiceRegistry();
            
            // Start the application
            System.out.println("Starting UI...");
            SwingUtilities.invokeLater(() -> {
                try {
                    SwingLoginView loginView = new SwingLoginView(serviceRegistry.getUserService());
                    loginView.setVisible(true);
                    System.out.println("Login view displayed successfully");
                } catch (Exception e) {
                    System.err.println("Error displaying login view: " + e.getMessage());
                    e.printStackTrace();
                }
            });
        } catch (Exception e) {
            System.err.println("Error initializing application: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Creates necessary data directories.
     */
    private static void createDataDirectories() {
        System.out.println("Creating data directories...");
        String homeDir = System.getProperty("user.home");
        String baseDir = homeDir + "/.securelocker";
        
        // Create base directory
        File baseDirFile = new File(baseDir);
        if (!baseDirFile.exists()) {
            boolean created = baseDirFile.mkdirs();
            System.out.println("Base directory created: " + created);
        }
        
        // Create lockers directory
        File lockersDirFile = new File(baseDir + "/lockers");
        if (!lockersDirFile.exists()) {
            boolean created = lockersDirFile.mkdirs();
            System.out.println("Lockers directory created: " + created);
        }
        
        // Create intruders directory
        File intrudersDirFile = new File(baseDir + "/intruders");
        if (!intrudersDirFile.exists()) {
            boolean created = intrudersDirFile.mkdirs();
            System.out.println("Intruders directory created: " + created);
        }
    }
}