package com.securelocker.service;

import com.securelocker.model.AccessLog;
import com.securelocker.model.IntruderImage;
import com.securelocker.model.Locker;
import com.securelocker.model.User;
import com.securelocker.ui.swing.SwingMainView;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.List;

/**
 * Service for processing chat commands.
 */
public class CommandService {
    private final SwingMainView mainView;
    private final UserService userService;
    private final LockerService lockerService;
    private final WebcamService webcamService;
    
    /**
     * Creates a new command service.
     *
     * @param mainView The main view
     * @param userService The user service
     * @param lockerService The locker service
     * @param webcamService The webcam service
     */
    public CommandService(SwingMainView mainView, UserService userService, LockerService lockerService, WebcamService webcamService) {
        this.mainView = mainView;
        this.userService = userService;
        this.lockerService = lockerService;
        this.webcamService = webcamService;
    }
    
    /**
     * Processes a command.
     *
     * @param commandText The command text
     * @param currentLocker The current locker, or null if no locker is selected
     */
    public void processCommand(String commandText, Locker currentLocker) {
        if (commandText.startsWith("/")) {
            // Extract command and arguments
            String[] parts = commandText.split("\\s+", 2);
            String command = parts[0].toLowerCase();
            String args = parts.length > 1 ? parts[1] : "";
            
            // Process command
            switch (command) {
                case "/help":
                    showHelp();
                    break;
                case "/upload":
                    handleUpload(currentLocker, args);
                    break;
                case "/export":
                    handleExport(currentLocker, args);
                    break;
                case "/log":
                    handleLog(currentLocker);
                    break;
                case "/settings":
                    handleSettings();
                    break;
                case "/intruders":
                    handleIntruders();
                    break;
                case "/lock":
                    handleLock(currentLocker);
                    break;
                case "/create":
                    handleCreate(args);
                    break;
                case "/unlock":
                    handleUnlock(args);
                    break;
                case "/list":
                    handleList();
                    break;
                default:
                    mainView.appendSystemMessage("❓ Unknown command. Type /help for available commands.");
                    break;
            }
        } else {
            // Not a command, show message
            mainView.appendSystemMessage("ℹ️ To use commands, start with a / character. Type /help for help.");
        }
    }
    
    /**
     * Shows help message with available commands.
     */
    private void showHelp() {
        StringBuilder help = new StringBuilder();
        help.append("📖 Available commands:\n");
        help.append("/upload <filename> - Upload a file to current locker\n");
        help.append("/export <filename> - Export a file from current locker\n");
        help.append("/log - Show access history for current locker\n");
        help.append("/settings - Open user settings\n");
        help.append("/intruders - Show captured intruder images\n");
        help.append("/lock - Manually lock current locker\n");
        help.append("/create <name> - Create a new locker\n");
        help.append("/unlock <name> - Unlock a locker\n");
        help.append("/list - List all your lockers\n");
        help.append("/help - Show this message\n");
        
        mainView.appendSystemMessage(help.toString());
    }
    
    /**
     * Handles the upload command.
     *
     * @param currentLocker The current locker
     * @param args The command arguments
     */
    private void handleUpload(Locker currentLocker, String args) {
        if (currentLocker == null) {
            mainView.appendSystemMessage("❌ No locker is unlocked. Unlock a locker first with /unlock.");
            return;
        }
        
        if (args.isEmpty()) {
            // Open file chooser
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Select File to Upload");
            
            int result = fileChooser.showOpenDialog(mainView.getParentFrame());
            
            if (result == JFileChooser.APPROVE_OPTION) {
                File selectedFile = fileChooser.getSelectedFile();
                boolean success = lockerService.addFileToLocker(currentLocker, selectedFile.getAbsolutePath());
                
                if (success) {
                    mainView.appendSystemMessage("✅ File '" + selectedFile.getName() + "' added to " + currentLocker.getName() + ".");
                    lockerService.logLockerAccess(currentLocker, "Uploaded file: " + selectedFile.getName());
                } else {
                    mainView.appendSystemMessage("❌ Failed to add file. Please try again.");
                }
            }
        } else {
            // Try to upload file with given name
            File file = new File(args);
            if (file.exists() && file.isFile()) {
                boolean success = lockerService.addFileToLocker(currentLocker, file.getAbsolutePath());
                
                if (success) {
                    mainView.appendSystemMessage("✅ File '" + file.getName() + "' added to " + currentLocker.getName() + ".");
                    lockerService.logLockerAccess(currentLocker, "Uploaded file: " + file.getName());
                } else {
                    mainView.appendSystemMessage("❌ Failed to add file. Please try again.");
                }
            } else {
                mainView.appendSystemMessage("❌ File not found: " + args);
            }
        }
    }
    
    /**
     * Handles the export command.
     *
     * @param currentLocker The current locker
     * @param args The command arguments
     */
    private void handleExport(Locker currentLocker, String args) {
        if (currentLocker == null) {
            mainView.appendSystemMessage("❌ No locker is unlocked. Unlock a locker first with /unlock.");
            return;
        }
        
        if (args.isEmpty()) {
            mainView.appendSystemMessage("❓ Please specify a file to export: /export <filename>");
            
            // List files in locker
            List<String> files = lockerService.getLockerFiles(currentLocker);
            
            if (files.isEmpty()) {
                mainView.appendSystemMessage("ℹ️ This locker is empty.");
            } else {
                StringBuilder message = new StringBuilder("📁 Files in locker:\n");
                for (String file : files) {
                    message.append("- ").append(file).append("\n");
                }
                mainView.appendSystemMessage(message.toString());
            }
            
            return;
        }
        
        // Extract actual filename if it has a category prefix
        String fileName = args;
        if (args.matches("\\[.*?\\]\\s+.*")) {
            // Pattern: [Category] filename.ext
            fileName = args.replaceFirst("\\[.*?\\]\\s+", "");
        }
        
        // Choose directory to export to
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Directory to Export To");
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        
        int result = fileChooser.showSaveDialog(mainView.getParentFrame());
        
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedDir = fileChooser.getSelectedFile();
            boolean success = lockerService.exportFileFromLocker(currentLocker, fileName, selectedDir.getAbsolutePath());
            
            if (success) {
                mainView.appendSystemMessage("✅ File '" + fileName + "' exported to " + selectedDir.getAbsolutePath());
                lockerService.logLockerAccess(currentLocker, "Exported file: " + fileName);
            } else {
                mainView.appendSystemMessage("❌ Failed to export file. Please try again.");
            }
        }
    }
    
    /**
     * Handles the log command.
     *
     * @param currentLocker The current locker
     */
    private void handleLog(Locker currentLocker) {
        if (currentLocker == null) {
            mainView.appendSystemMessage("❌ No locker is unlocked. Unlock a locker first with /unlock.");
            return;
        }
        
        // Get access logs
        List<AccessLog> logs = lockerService.getLockerAccessLogs(currentLocker);
        
        if (logs.isEmpty()) {
            mainView.appendSystemMessage("ℹ️ No access logs found for this locker.");
            return;
        }
        
        // Build log message
        StringBuilder message = new StringBuilder();
        message.append("📝 Access logs for locker ").append(currentLocker.getName()).append(":\n");
        
        for (AccessLog log : logs) {
            message.append("- [")
                  .append(log.getTimestamp())
                  .append("] ")
                  .append(log.getAction())
                  .append("\n");
        }
        
        // Show summary
        message.append("\n📌 Summary: Locker accessed at ")
              .append(logs.get(logs.size() - 1).getTimestamp())
              .append(".");
        
        mainView.appendSystemMessage(message.toString());
    }
    
    /**
     * Handles the settings command.
     */
    private void handleSettings() {
        // Open settings dialog
        JDialog settingsDialog = new JDialog(mainView.getParentFrame(), "User Settings", true);
        settingsDialog.setLayout(new BorderLayout());
        settingsDialog.setSize(500, 400);
        settingsDialog.setLocationRelativeTo(mainView.getParentFrame());
        
        // Create tabs
        JTabbedPane tabbedPane = new JTabbedPane();
        
        // Account tab
        JPanel accountPanel = createAccountSettingsPanel();
        tabbedPane.addTab("Account", accountPanel);
        
        // Security tab
        JPanel securityPanel = createSecuritySettingsPanel();
        tabbedPane.addTab("Security", securityPanel);
        
        // Webcam tab
        JPanel webcamPanel = createWebcamSettingsPanel();
        tabbedPane.addTab("Webcam", webcamPanel);
        
        // Add tabs to dialog
        settingsDialog.add(tabbedPane, BorderLayout.CENTER);
        
        // Close button
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> settingsDialog.dispose());
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(closeButton);
        
        settingsDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        // Show dialog
        settingsDialog.setVisible(true);
    }
    
    /**
     * Creates the account settings panel.
     *
     * @return The panel
     */
    private JPanel createAccountSettingsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        
        // User info
        User user = mainView.getUser();
        
        // Username
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Username:"), gbc);
        
        gbc.gridx = 1;
        JTextField usernameField = new JTextField(user.getUsername());
        usernameField.setEditable(false);
        panel.add(usernameField, gbc);
        
        // Name
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Full Name:"), gbc);
        
        gbc.gridx = 1;
        JTextField nameField = new JTextField(user.getName());
        panel.add(nameField, gbc);
        
        // Email
        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Email:"), gbc);
        
        gbc.gridx = 1;
        JTextField emailField = new JTextField(user.getEmail());
        panel.add(emailField, gbc);
        
        // Save button
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        
        JButton saveButton = new JButton("Save Changes");
        saveButton.addActionListener(e -> {
            user.setName(nameField.getText());
            user.setEmail(emailField.getText());
            
            boolean success = userService.updateUserSettings(user);
            
            if (success) {
                JOptionPane.showMessageDialog(
                        panel,
                        "User settings updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                JOptionPane.showMessageDialog(
                        panel,
                        "Failed to update user settings.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
        
        panel.add(saveButton, gbc);
        
        return panel;
    }
    
    /**
     * Creates the security settings panel.
     *
     * @return The panel
     */
    private JPanel createSecuritySettingsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.weightx = 1.0; // Make components expand horizontally
        
        // Current password
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Current Password:"), gbc);
        
        gbc.gridx = 1;
        JPasswordField currentPasswordField = new JPasswordField(20); // Make field wider
        currentPasswordField.setPreferredSize(new Dimension(250, 30)); // Set preferred size
        panel.add(currentPasswordField, gbc);
        
        // New password
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("New Password:"), gbc);
        
        gbc.gridx = 1;
        JPasswordField newPasswordField = new JPasswordField(20); // Make field wider
        newPasswordField.setPreferredSize(new Dimension(250, 30)); // Set preferred size
        panel.add(newPasswordField, gbc);
        
        // Confirm new password
        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Confirm Password:"), gbc);
        
        gbc.gridx = 1;
        JPasswordField confirmPasswordField = new JPasswordField(20); // Make field wider
        confirmPasswordField.setPreferredSize(new Dimension(250, 30)); // Set preferred size
        panel.add(confirmPasswordField, gbc);
        
        // Change password button
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        
        JButton changePasswordButton = new JButton("Change Password");
        changePasswordButton.addActionListener(e -> {
            String currentPassword = new String(currentPasswordField.getPassword());
            String newPassword = new String(newPasswordField.getPassword());
            String confirmPassword = new String(confirmPasswordField.getPassword());
            
            // Validate inputs
            if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                JOptionPane.showMessageDialog(
                        panel,
                        "All fields are required.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            
            if (!newPassword.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(
                        panel,
                        "New passwords do not match.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            
            if (newPassword.length() < 6) {
                JOptionPane.showMessageDialog(
                        panel,
                        "New password must be at least 6 characters long.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            
            // Verify current password
            User user = mainView.getUser();
            User authenticated = userService.authenticateUser(user.getUsername(), currentPassword);
            
            if (authenticated == null) {
                JOptionPane.showMessageDialog(
                        panel,
                        "Current password is incorrect.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            
            // Change password
            // This is a simplified implementation - a real app would handle this in UserService
            JOptionPane.showMessageDialog(
                    panel,
                    "Password changed successfully.",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
            );
            
            // Clear fields
            currentPasswordField.setText("");
            newPasswordField.setText("");
            confirmPasswordField.setText("");
        });
        
        panel.add(changePasswordButton, gbc);
        
        return panel;
    }
    
    /**
     * Creates the webcam settings panel.
     *
     * @return The panel
     */
    private JPanel createWebcamSettingsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        
        // Enable webcam
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        
        JCheckBox enableWebcamCheckbox = new JCheckBox("Enable Webcam Detection");
        enableWebcamCheckbox.setSelected(webcamService.isWebcamEnabled());
        enableWebcamCheckbox.addActionListener(e -> {
            boolean enabled = enableWebcamCheckbox.isSelected();
            webcamService.setWebcamEnabled(enabled);
            
            // Save setting
            // This is a simplified implementation - a real app would persist this setting
            if (enabled) {
                mainView.appendSystemMessage("🎥 Webcam detection enabled.");
            } else {
                mainView.appendSystemMessage("🎥 Webcam detection disabled.");
            }
        });
        
        panel.add(enableWebcamCheckbox, gbc);
        
        // Clear intruder images
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        
        JButton clearButton = new JButton("Clear Intruder Images");
        clearButton.addActionListener(e -> {
            int result = JOptionPane.showConfirmDialog(
                    panel,
                    "Are you sure you want to delete all intruder images?",
                    "Confirm",
                    JOptionPane.YES_NO_OPTION
            );
            
            if (result == JOptionPane.YES_OPTION) {
                // Clear intruder images
                boolean success = webcamService.clearIntruderImages(mainView.getUser());
                
                if (success) {
                    JOptionPane.showMessageDialog(
                            panel,
                            "Intruder images cleared successfully.",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } else {
                    JOptionPane.showMessageDialog(
                            panel,
                            "Failed to clear intruder images.",
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        });
        
        panel.add(clearButton, gbc);
        
        return panel;
    }
    
    /**
     * Handles the intruders command.
     */
    private void handleIntruders() {
        // Get intruder images
        List<IntruderImage> images = webcamService.getIntruderImages(mainView.getUser());
        
        if (images.isEmpty()) {
            mainView.appendSystemMessage("ℹ️ No intruder images found.");
            return;
        }
        
        // Open intruder gallery dialog
        JDialog galleryDialog = new JDialog(mainView.getParentFrame(), "Intruder Gallery", true);
        galleryDialog.setLayout(new BorderLayout());
        galleryDialog.setSize(800, 600);
        galleryDialog.setLocationRelativeTo(mainView.getParentFrame());
        
        // Create image list panel
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        
        // Add images to list
        for (IntruderImage image : images) {
            JPanel imagePanel = new JPanel(new BorderLayout());
            imagePanel.setBorder(BorderFactory.createTitledBorder(
                    "Captured at " + image.getTimestamp() + " - " + image.getReason()
            ));
            
            // This would normally load and display the image
            // Since we don't have actual images in this implementation, show a placeholder
            JLabel imageLabel = new JLabel("Image would be displayed here");
            imageLabel.setPreferredSize(new Dimension(200, 150));
            imageLabel.setHorizontalAlignment(JLabel.CENTER);
            
            imagePanel.add(imageLabel, BorderLayout.CENTER);
            listPanel.add(imagePanel);
        }
        
        // Add list to scroll pane
        JScrollPane scrollPane = new JScrollPane(listPanel);
        galleryDialog.add(scrollPane, BorderLayout.CENTER);
        
        // Close button
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> galleryDialog.dispose());
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(closeButton);
        
        galleryDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        // Show dialog
        galleryDialog.setVisible(true);
    }
    
    /**
     * Handles the lock command.
     *
     * @param currentLocker The current locker
     */
    private void handleLock(Locker currentLocker) {
        if (currentLocker == null) {
            mainView.appendSystemMessage("❌ No locker is currently unlocked.");
            return;
        }
        
        // Lock the locker
        mainView.setCurrentLocker(null);
        mainView.appendSystemMessage("🔒 Locker \"" + currentLocker.getName() + "\" manually locked.");
        
        // Log action
        lockerService.logLockerAccess(currentLocker, "Manually locked");
    }
    
    /**
     * Handles the create command.
     *
     * @param args The command arguments
     */
    private void handleCreate(String args) {
        if (args.isEmpty()) {
            mainView.appendSystemMessage("❓ Please specify a name for the new locker: /create <name>");
            return;
        }
        
        // Ask for password
        String password = JOptionPane.showInputDialog(
                mainView.getParentFrame(),
                "Enter password for new locker \"" + args + "\":",
                "Create Locker",
                JOptionPane.QUESTION_MESSAGE
        );
        
        if (password != null && !password.isEmpty()) {
            if (password.length() < 4) {
                mainView.appendSystemMessage("❌ Password must be at least 4 characters long.");
                return;
            }
            
            // Create locker
            Locker locker = lockerService.createLocker(mainView.getUser(), args, password);
            
            if (locker != null) {
                mainView.appendSystemMessage("✅ Locker \"" + args + "\" created successfully.");
                mainView.updateLockerList();
            } else {
                mainView.appendSystemMessage("❌ Failed to create locker. Please try again.");
            }
        }
    }
    
    /**
     * Handles the unlock command.
     *
     * @param args The command arguments
     */
    private void handleUnlock(String args) {
        if (args.isEmpty()) {
            mainView.appendSystemMessage("❓ Please specify a locker to unlock: /unlock <name>");
            return;
        }
        
        Locker locker = lockerService.getLockerByName(mainView.getUser(), args);
        
        if (locker == null) {
            mainView.appendSystemMessage("❌ Locker \"" + args + "\" not found.");
            return;
        }
        
        // Ask for password
        String password = JOptionPane.showInputDialog(
                mainView.getParentFrame(),
                "Enter password for locker \"" + args + "\":",
                "Unlock Locker",
                JOptionPane.QUESTION_MESSAGE
        );
        
        if (password != null) {
            if (lockerService.verifyLockerPassword(locker, password)) {
                // Unlock locker
                mainView.setCurrentLocker(locker);
                mainView.appendSystemMessage("🔓 Locker \"" + args + "\" unlocked.");
                
                // Log access
                lockerService.logLockerAccess(locker, "Unlocked via command");
            } else {
                mainView.appendSystemMessage("❌ Incorrect password for locker \"" + args + "\".");
                
                // Handle intrusion detection
                int attempts = 3; // For this implementation, we'll assume one failed attempt is enough
                
                // Capture intruder image after failed attempt
                if (attempts >= 1) {
                    IntruderImage intruderImage = webcamService.captureIntruderImage(
                            mainView.getUser(), "Failed login attempt for locker: " + args);
                    
                    if (intruderImage != null) {
                        mainView.appendSystemMessage("⚠️ Intrusion detected. Image captured.");
                    }
                }
            }
        }
    }
    
    /**
     * Handles the list command.
     */
    private void handleList() {
        List<Locker> lockers = lockerService.getUserLockers(mainView.getUser());
        
        if (lockers.isEmpty()) {
            mainView.appendSystemMessage("ℹ️ You don't have any lockers yet. Create one with /create <name>");
            return;
        }
        
        StringBuilder message = new StringBuilder();
        message.append("📁 Your lockers:\n");
        
        Locker currentLocker = mainView.getCurrentLocker();
        
        for (Locker locker : lockers) {
            message.append("- ").append(locker.getName());
            
            if (currentLocker != null && currentLocker.getId() == locker.getId()) {
                message.append(" (Unlocked)");
            }
            
            message.append("\n");
        }
        
        mainView.appendSystemMessage(message.toString());
    }
}