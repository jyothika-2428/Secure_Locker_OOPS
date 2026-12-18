package com.securelocker.ui.swing;

import com.securelocker.model.AccessLog;
import com.securelocker.model.IntruderImage;
import com.securelocker.model.Locker;
import com.securelocker.model.User;
import com.securelocker.service.CommandService;
import com.securelocker.service.LockerService;
import com.securelocker.service.UserService;
import com.securelocker.service.WebcamService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.Desktop;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Main application window using Swing UI.
 */
public class SwingMainView extends JFrame {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    
    private final UserService userService;
    private final LockerService lockerService;
    private final WebcamService webcamService;
    private CommandService commandService;
    
    private User user;
    private Locker currentLocker;
    
    // UI components
    private JPanel contentPane;
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;
    private JButton logoutButton;
    private JButton uploadButton;
    private JButton exportButton;
    private JButton viewLogButton;
    private JButton settingsButton;
    private JButton intrudersButton;
    private JButton fileInfoButton;
    private JButton openFileButton;
    private JButton secureNotepadButton;
    private JButton deleteFileButton;
    private JList<String> lockerList;
    private DefaultListModel<String> lockersListModel;
    private JList<String> filesList;
    private DefaultListModel<String> filesListModel;
    private JLabel statusLabel;
    private Timer autoLockTimer;
    
    /**
     * Creates the main application window.
     *
     * @param userService The user service
     * @param lockerService The locker service
     * @param webcamService The webcam service
     */
    public SwingMainView(UserService userService, LockerService lockerService, WebcamService webcamService) {
        this.userService = userService;
        this.lockerService = lockerService;
        this.webcamService = webcamService;
        
        initUI();
    }
    
    /**
     * Sets the command service after creation to avoid circular references.
     *
     * @param commandService The command service
     */
    public void setCommandService(CommandService commandService) {
        this.commandService = commandService;
    }
    
    /**
     * Initializes the UI components.
     */
    private void initUI() {
        setTitle("Secure Locker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        
        contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(10, 10, 10, 10));
        contentPane.setLayout(new BorderLayout(10, 10));
        setContentPane(contentPane);
        
        // Split pane for lockers list and chat area
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(200);
        contentPane.add(splitPane, BorderLayout.CENTER);
        
        // Left panel - Lockers list
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        leftPanel.setBorder(new TitledBorder("Your Lockers"));
        
        lockersListModel = new DefaultListModel<>();
        lockerList = new JList<>(lockersListModel);
        lockerList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lockerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && lockerList.getSelectedIndex() != -1) {
                handleLockerSelection();
            }
        });
        
        JScrollPane lockerScrollPane = new JScrollPane(lockerList);
        leftPanel.add(lockerScrollPane, BorderLayout.CENTER);
        
        // Locker actions panel
        JPanel lockerActionsPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        
        JButton createButton = new JButton("Create Locker");
        createButton.addActionListener(this::createLockerAction);
        
        JButton unlockButton = new JButton("Unlock Locker");
        unlockButton.addActionListener(this::unlockLockerAction);
        
        JButton lockButton = new JButton("Lock Current");
        lockButton.addActionListener(this::lockLockerAction);
        
        lockerActionsPanel.add(createButton);
        lockerActionsPanel.add(unlockButton);
        lockerActionsPanel.add(lockButton);
        
        leftPanel.add(lockerActionsPanel, BorderLayout.SOUTH);
        splitPane.setLeftComponent(leftPanel);
        
        // Right panel with multiple components
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        
        // Create a split pane for buttons and files
        JSplitPane rightSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        rightSplitPane.setDividerLocation(300);
        
        // Upper panel - File list
        JPanel fileListPanel = new JPanel(new BorderLayout(5, 5));
        fileListPanel.setBorder(new TitledBorder("Files"));
        
        filesListModel = new DefaultListModel<>();
        filesList = new JList<>(filesListModel);
        filesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        filesList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && filesList.getSelectedIndex() != -1) {
                // Enable file operations buttons when a file is selected
                exportButton.setEnabled(true);
                fileInfoButton.setEnabled(true);
                openFileButton.setEnabled(true);
                deleteFileButton.setEnabled(true);
            }
        });
        
        JScrollPane filesScrollPane = new JScrollPane(filesList);
        fileListPanel.add(filesScrollPane, BorderLayout.CENTER);
        
        // File operations panel
        JPanel fileOpsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        uploadButton = new JButton("Upload File");
        uploadButton.addActionListener(e -> handleUploadAction());
        
        exportButton = new JButton("Export File");
        exportButton.addActionListener(e -> handleExportAction());
        exportButton.setEnabled(false);
        
        fileInfoButton = new JButton("File Info");
        fileInfoButton.addActionListener(e -> handleFileInfoAction());
        fileInfoButton.setEnabled(false);
        
        openFileButton = new JButton("Open File");
        openFileButton.addActionListener(e -> handleOpenFileAction());
        openFileButton.setEnabled(false);
        
        deleteFileButton = new JButton("Delete File");
        deleteFileButton.addActionListener(e -> handleDeleteFileAction());
        deleteFileButton.setEnabled(false);
        
        fileOpsPanel.add(uploadButton);
        fileOpsPanel.add(exportButton);
        fileOpsPanel.add(fileInfoButton);
        fileOpsPanel.add(openFileButton);
        fileOpsPanel.add(deleteFileButton);
        
        fileListPanel.add(fileOpsPanel, BorderLayout.SOUTH);
        
        // Lower panel - System log and buttons
        JPanel lowerPanel = new JPanel(new BorderLayout(5, 5));
        
        // System message area (was chat area)
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        JScrollPane chatScrollPane = new JScrollPane(chatArea);
        chatScrollPane.setBorder(new TitledBorder("System Messages"));
        lowerPanel.add(chatScrollPane, BorderLayout.CENTER);
        
        // Additional control buttons panel
        JPanel controlPanel = new JPanel(new GridLayout(1, 4, 5, 5));
        
        viewLogButton = new JButton("View Access Log");
        viewLogButton.addActionListener(e -> handleViewLogAction());
        
        settingsButton = new JButton("Settings");
        settingsButton.addActionListener(e -> handleSettingsAction());
        
        intrudersButton = new JButton("Intruder Images");
        intrudersButton.addActionListener(e -> handleIntrudersAction());
        
        secureNotepadButton = new JButton("Secure Notepad");
        secureNotepadButton.addActionListener(e -> handleSecureNotepadAction());
        
        controlPanel.add(viewLogButton);
        controlPanel.add(settingsButton);
        controlPanel.add(intrudersButton);
        controlPanel.add(secureNotepadButton);
        
        lowerPanel.add(controlPanel, BorderLayout.SOUTH);
        
        // Add panels to the right split pane
        rightSplitPane.setTopComponent(fileListPanel);
        rightSplitPane.setBottomComponent(lowerPanel);
        
        // Add split pane to the right panel
        rightPanel.add(rightSplitPane, BorderLayout.CENTER);
        
        // Set as the right component of the main split pane
        splitPane.setRightComponent(rightPanel);
        
        // Status bar with logout button
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusLabel = new JLabel("Not logged in");
        statusLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
        
        logoutButton = new JButton("Logout");
        logoutButton.addActionListener(this::logoutAction);
        
        statusPanel.add(statusLabel, BorderLayout.CENTER);
        statusPanel.add(logoutButton, BorderLayout.EAST);
        contentPane.add(statusPanel, BorderLayout.SOUTH);
        
        // Auto-lock timer
        autoLockTimer = new Timer(60000, e -> checkAutoLock());
        autoLockTimer.setRepeats(true);
        
        // Window close handler
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cleanup();
            }
        });
        
        // Welcome message
        appendSystemMessage("📱 Welcome to Secure Locker App!\n" +
                "Type /help to see available commands.\n" +
                "To protect your files, create or unlock a locker first.");
    }
    
    /**
     * Sets the current user.
     *
     * @param user The user
     */
    public void setUser(User user) {
        this.user = user;
        updateLockerList();
        updateStatus();
        
        // Set auto-lock timer interval
        autoLockTimer.setDelay(user.getAutoLockMinutes() * 60000);
        autoLockTimer.start();
        
        // Welcome the user
        appendSystemMessage("👋 Welcome, " + user.getName() + "!");
        appendSystemMessage("You have " + lockersListModel.size() + " lockers.");
        
        if (user.isWebcamEnabled()) {
            appendSystemMessage("ℹ️ Webcam intrusion detection is enabled.");
        }
    }
    
    /**
     * Gets the current user.
     *
     * @return The user
     */
    public User getUser() {
        return user;
    }
    
    /**
     * Sets the current locker.
     *
     * @param locker The locker
     */
    public void setCurrentLocker(Locker locker) {
        this.currentLocker = locker;
        updateStatus();
        updateFilesList(); // Update the files list when locker changes
    }
    
    /**
     * Gets the current locker.
     *
     * @return The current locker
     */
    public Locker getCurrentLocker() {
        return currentLocker;
    }
    
    /**
     * Gets the parent frame.
     *
     * @return The parent frame
     */
    public JFrame getParentFrame() {
        return this;
    }
    
    /**
     * Updates the locker list.
     */
    public void updateLockerList() {
        lockersListModel.clear();
        
        List<Locker> lockers = lockerService.getUserLockers(user);
        for (Locker locker : lockers) {
            String displayName = locker.getName();
            
            if (currentLocker != null && currentLocker.getId() == locker.getId()) {
                displayName += " (Unlocked)";
            }
            
            lockersListModel.addElement(displayName);
        }
    }
    
    /**
     * Updates the status bar.
     */
    private void updateStatus() {
        String status;
        
        if (user == null) {
            status = "Not logged in";
        } else if (currentLocker == null) {
            status = "Logged in as " + user.getName() + " | No locker unlocked";
        } else {
            status = "Logged in as " + user.getName() + " | Locker: " + currentLocker.getName();
        }
        
        // Add current time to status
        status += " | " + LocalDateTime.now().format(TIME_FORMATTER);
        
        statusLabel.setText(status);
    }
    
    /**
     * Appends a system message to the chat area.
     *
     * @param message The message
     */
    public void appendSystemMessage(String message) {
        String timestamp = "[" + LocalDateTime.now().format(TIME_FORMATTER) + "] ";
        chatArea.append(timestamp + message + "\n");
        
        // Scroll to bottom
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }
    
    /**
     * Sends a command.
     */
    private void sendCommand() {
        String command = inputField.getText().trim();
        
        if (!command.isEmpty()) {
            // Clear input field
            inputField.setText("");
            
            // Add to chat area
            chatArea.append("> " + command + "\n");
            
            // Process command
            if (commandService != null) {
                commandService.processCommand(command, currentLocker);
            }
        }
    }
    
    /**
     * Handles locker selection from the list.
     */
    private void handleLockerSelection() {
        int selectedIndex = lockerList.getSelectedIndex();
        
        if (selectedIndex >= 0 && user != null) {
            List<Locker> lockers = lockerService.getUserLockers(user);
            
            if (selectedIndex < lockers.size()) {
                Locker selectedLocker = lockers.get(selectedIndex);
                
                // If this is already the current locker, do nothing
                if (currentLocker != null && currentLocker.getId() == selectedLocker.getId()) {
                    return;
                }
                
                // Ask for password to unlock
                unlockSelectedLocker(selectedLocker);
            }
        }
    }
    
    /**
     * Creates a new locker.
     *
     * @param e The action event
     */
    private void createLockerAction(ActionEvent e) {
        String name = JOptionPane.showInputDialog(this, "Enter name for new locker:", "Create Locker", JOptionPane.QUESTION_MESSAGE);
        
        if (name != null && !name.trim().isEmpty()) {
            name = name.trim();
            
            // Check if locker with this name already exists
            if (lockerService.getLockerByName(user, name) != null) {
                JOptionPane.showMessageDialog(this, "A locker with this name already exists.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Ask for password
            JPasswordField passwordField = new JPasswordField();
            int result = JOptionPane.showConfirmDialog(this, passwordField, "Enter Password for Locker", JOptionPane.OK_CANCEL_OPTION);
            
            if (result == JOptionPane.OK_OPTION) {
                String password = new String(passwordField.getPassword());
                
                if (password.length() < 4) {
                    JOptionPane.showMessageDialog(this, "Password must be at least 4 characters long.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                // Create locker
                Locker locker = lockerService.createLocker(user, name, password);
                
                if (locker != null) {
                    updateLockerList();
                    appendSystemMessage("✅ Locker \"" + name + "\" created successfully.");
                } else {
                    appendSystemMessage("❌ Failed to create locker. Please try again.");
                }
            }
        }
    }
    
    /**
     * Unlocks a locker.
     *
     * @param e The action event
     */
    private void unlockLockerAction(ActionEvent e) {
        int selectedIndex = lockerList.getSelectedIndex();
        
        if (selectedIndex >= 0) {
            List<Locker> lockers = lockerService.getUserLockers(user);
            
            if (selectedIndex < lockers.size()) {
                unlockSelectedLocker(lockers.get(selectedIndex));
            }
        } else {
            JOptionPane.showMessageDialog(this, "Please select a locker to unlock.", "Unlock Locker", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    /**
     * Unlocks the selected locker.
     *
     * @param locker The locker to unlock
     */
    private void unlockSelectedLocker(Locker locker) {
        // Ask for password
        JPasswordField passwordField = new JPasswordField();
        int result = JOptionPane.showConfirmDialog(this, passwordField, "Enter Password for " + locker.getName(), JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String password = new String(passwordField.getPassword());
            
            if (lockerService.verifyLockerPassword(locker, password)) {
                // Set as current locker
                setCurrentLocker(locker);
                updateLockerList(); // Update to show unlocked status
                
                appendSystemMessage("🔓 Locker \"" + locker.getName() + "\" unlocked.");
                
                // Log access
                lockerService.logLockerAccess(locker, "Unlocked via UI");
            } else {
                appendSystemMessage("❌ Incorrect password for locker \"" + locker.getName() + "\".");
                
                // Handle intrusion detection
                if (user != null && user.isWebcamEnabled()) {
                    webcamService.captureIntruderImage(user, "Failed unlock attempt for locker: " + locker.getName());
                    appendSystemMessage("⚠️ Intrusion attempt detected. Image captured.");
                }
            }
        }
    }
    
    /**
     * Locks the current locker.
     *
     * @param e The action event
     */
    private void lockLockerAction(ActionEvent e) {
        if (currentLocker != null) {
            lockCurrentLocker("Manually locked via UI");
        } else {
            JOptionPane.showMessageDialog(this, "No locker is currently unlocked.", "Lock Locker", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    /**
     * Locks the current locker.
     *
     * @param reason The reason for locking
     */
    private void lockCurrentLocker(String reason) {
        if (currentLocker != null) {
            Locker locker = currentLocker;
            setCurrentLocker(null);
            updateLockerList(); // Update to remove unlocked status
            
            appendSystemMessage("🔒 Locker \"" + locker.getName() + "\" locked.");
            
            // Log access
            lockerService.logLockerAccess(locker, reason);
        }
    }
    
    /**
     * Checks if auto-lock should be applied.
     */
    private void checkAutoLock() {
        if (currentLocker != null && user != null) {
            // Auto-lock after configured minutes of inactivity
            lockCurrentLocker("Auto-locked after " + user.getAutoLockMinutes() + " minutes");
        }
    }
    
    /**
     * Handles the logout action.
     * 
     * @param e The action event
     */
    private void logoutAction(ActionEvent e) {
        // Lock any unlocked locker
        if (currentLocker != null) {
            lockCurrentLocker("Logged out");
        }
        
        // Clean up resources
        cleanup();
        
        // Hide main window
        setVisible(false);
        
        // Show login view
        SwingLoginView loginView = new SwingLoginView(userService);
        loginView.setVisible(true);
        
        // Log the action
        appendSystemMessage("👋 Logged out successfully.");
        
        // Dispose this window after a short delay to allow message to be seen
        Timer timer = new Timer(1500, event -> dispose());
        timer.setRepeats(false);
        timer.start();
    }
    
    /**
     * Updates the file list when a locker is unlocked
     */
    public void updateFilesList() {
        filesListModel.clear();
        
        if (currentLocker == null) {
            return;
        }
        
        List<String> files = lockerService.getLockerFiles(currentLocker);
        
        for (String file : files) {
            filesListModel.addElement(file);
        }
        
        // Disable file buttons until a file is selected
        exportButton.setEnabled(false);
        fileInfoButton.setEnabled(false);
        openFileButton.setEnabled(false);
        deleteFileButton.setEnabled(false);
        
        // Update upload button based on locker state
        uploadButton.setEnabled(currentLocker != null);
    }
    
    /**
     * Handles the upload file action
     */
    private void handleUploadAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Upload Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Open file chooser
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select File to Upload");
        
        int result = fileChooser.showOpenDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            boolean success = lockerService.addFileToLocker(currentLocker, selectedFile.getAbsolutePath());
            
            if (success) {
                appendSystemMessage("✅ File '" + selectedFile.getName() + "' added to " + currentLocker.getName() + ".");
                lockerService.logLockerAccess(currentLocker, "Uploaded file: " + selectedFile.getName());
                updateFilesList(); // Refresh the files list
            } else {
                appendSystemMessage("❌ Failed to add file. Please try again.");
            }
        }
    }
    
    /**
     * Handles the export file action
     */
    private void handleExportAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Export Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedIndex = filesList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a file to export.", 
                    "Export Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String fileName = filesList.getSelectedValue();
        
        // Extract actual filename if it has a category prefix
        if (fileName.matches("\\[.*?\\]\\s+.*")) {
            // Pattern: [Category] filename.ext
            fileName = fileName.replaceFirst("\\[.*?\\]\\s+", "");
        }
        
        // Choose directory to export to
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Directory to Export To");
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        
        int result = fileChooser.showSaveDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedDir = fileChooser.getSelectedFile();
            boolean success = lockerService.exportFileFromLocker(currentLocker, fileName, selectedDir.getAbsolutePath());
            
            if (success) {
                appendSystemMessage("✅ File '" + fileName + "' exported to " + selectedDir.getAbsolutePath());
                lockerService.logLockerAccess(currentLocker, "Exported file: " + fileName);
            } else {
                appendSystemMessage("❌ Failed to export file. Please try again.");
            }
        }
    }
    
    /**
     * Handles the file info action
     */
    private void handleFileInfoAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Info Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedIndex = filesList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a file first.", 
                    "Info Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String fileName = filesList.getSelectedValue();
        String originalName = fileName;
        
        // Extract category and file name
        String category = "Other";
        if (fileName.matches("\\[.*?\\]\\s+.*")) {
            category = fileName.substring(1, fileName.indexOf("]"));
            fileName = fileName.replaceFirst("\\[.*?\\]\\s+", "");
        }
        
        // Get file extension
        String extension = "";
        int lastDotPos = fileName.lastIndexOf('.');
        if (lastDotPos > 0) {
            extension = fileName.substring(lastDotPos + 1).toLowerCase();
        }
        
        // Build info message
        StringBuilder info = new StringBuilder();
        info.append("File Name: ").append(fileName).append("\n");
        info.append("Category: ").append(category).append("\n");
        info.append("File Type: ").append(extension.toUpperCase()).append("\n");
        
        // Add file type description based on extension
        if (extension.equals("pdf")) {
            info.append("Description: Adobe PDF document\n");
        } else if (extension.equals("docx") || extension.equals("doc")) {
            info.append("Description: Microsoft Word document\n");
        } else if (extension.equals("xlsx") || extension.equals("xls")) {
            info.append("Description: Microsoft Excel spreadsheet\n");
        } else if (extension.equals("jpg") || extension.equals("jpeg")) {
            info.append("Description: JPEG image file\n");
        } else if (extension.equals("png")) {
            info.append("Description: PNG image file\n");
        } else if (extension.equals("mp3")) {
            info.append("Description: MP3 audio file\n");
        } else if (extension.equals("wav")) {
            info.append("Description: WAV audio file\n");
        } else if (extension.equals("mp4")) {
            info.append("Description: MP4 video file\n");
        } else if (extension.equals("txt")) {
            info.append("Description: Text file\n");
        } else {
            info.append("Description: ").append(extension.toUpperCase()).append(" file\n");
        }
        
        info.append("Location: Stored in your secure locker: ").append(currentLocker.getName());
        
        JOptionPane.showMessageDialog(this, info.toString(), "File Information", JOptionPane.INFORMATION_MESSAGE);
    }
    
    /**
     * Handles the open file action
     */
    private void handleOpenFileAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Open Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedIndex = filesList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a file to open.", 
                    "Open Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Export to a temporary location first
        String fileName = filesList.getSelectedValue();
        
        // Extract actual filename if it has a category prefix
        if (fileName.matches("\\[.*?\\]\\s+.*")) {
            // Pattern: [Category] filename.ext
            fileName = fileName.replaceFirst("\\[.*?\\]\\s+", "");
        }
        
        // Create temp directory
        String tempDir = System.getProperty("java.io.tmpdir");
        String tempFilePath = tempDir + "/" + fileName;
        
        boolean success = lockerService.exportFileFromLocker(currentLocker, fileName, tempDir);
        
        if (success) {
            try {
                // Try to open the file with default system application
                File file = new File(tempFilePath);
                
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(file);
                    appendSystemMessage("✅ Opening file: " + fileName);
                    
                    // Delete the temp file when JVM exits
                    file.deleteOnExit();
                    
                    // Log access
                    lockerService.logLockerAccess(currentLocker, "Opened file: " + fileName);
                } else {
                    appendSystemMessage("❌ Desktop not supported. Cannot open file automatically.");
                }
            } catch (Exception ex) {
                appendSystemMessage("❌ Error opening file: " + ex.getMessage());
            }
        } else {
            appendSystemMessage("❌ Failed to prepare file for opening. Please try again.");
        }
    }
    
    /**
     * Handles the view log action
     */
    private void handleViewLogAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Log View Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Get access logs
        List<AccessLog> logs = lockerService.getLockerAccessLogs(currentLocker);
        
        if (logs.isEmpty()) {
            appendSystemMessage("ℹ️ No access logs found for this locker.");
            return;
        }
        
        // Create a nicer display for logs
        JDialog logDialog = new JDialog(this, "Access Logs: " + currentLocker.getName(), true);
        logDialog.setLayout(new BorderLayout());
        logDialog.setSize(600, 400);
        logDialog.setLocationRelativeTo(this);
        
        // Create table model for logs
        String[] columnNames = {"Time", "Action"};
        Object[][] data = new Object[logs.size()][2];
        
        for (int i = 0; i < logs.size(); i++) {
            AccessLog log = logs.get(i);
            data[i][0] = log.getTimestamp().toString();
            data[i][1] = log.getAction();
        }
        
        JTable logTable = new JTable(data, columnNames);
        logTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        logTable.getColumnModel().getColumn(1).setPreferredWidth(450);
        
        JScrollPane scrollPane = new JScrollPane(logTable);
        logDialog.add(scrollPane, BorderLayout.CENTER);
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> logDialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(closeButton);
        logDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        logDialog.setVisible(true);
    }
    
    /**
     * Handles the settings action
     */
    private void handleSettingsAction() {
        // This will call the existing method in CommandService
        if (commandService != null) {
            commandService.processCommand("/settings", currentLocker);
        }
    }
    
    /**
     * Handles the intruders action
     */
    private void handleIntrudersAction() {
        // This will display intruder images
        if (user == null) {
            return;
        }
        
        // Check if there are any intruder images
        List<IntruderImage> images = webcamService.getIntruderImages(user);
        
        if (images.isEmpty()) {
            appendSystemMessage("ℹ️ No intruder images found.");
            JOptionPane.showMessageDialog(this, "No intruder detection images found for your account.", 
                    "Intruder Detection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Require password verification before showing intruder images
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, 
                    "You must have an unlocked locker to view intruder images.\nPlease unlock a locker first.", 
                    "Security Verification Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Verify with locker password
        JPasswordField passwordField = new JPasswordField();
        int result = JOptionPane.showConfirmDialog(this, passwordField, 
                "Enter locker password to view intruder images", JOptionPane.OK_CANCEL_OPTION);
        
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        
        String password = new String(passwordField.getPassword());
        
        // Verify password
        if (!lockerService.verifyLockerPassword(currentLocker, password)) {
            JOptionPane.showMessageDialog(this, "Incorrect password. Access denied.", 
                    "Security Verification Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Log the successful verification
        lockerService.logLockerAccess(currentLocker, "Viewed intruder images");
        appendSystemMessage("🔒 Password verified. Showing intruder images.");
        
        // Create a dialog to display intruder images
        JDialog intruderDialog = new JDialog(this, "Intruder Detection Images", true);
        intruderDialog.setLayout(new BorderLayout());
        intruderDialog.setSize(800, 600);
        intruderDialog.setLocationRelativeTo(this);
        
        // Create a split pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        
        // List of intruder events
        DefaultListModel<String> intruderListModel = new DefaultListModel<>();
        for (IntruderImage image : images) {
            intruderListModel.addElement(image.getTimestamp() + " - " + image.getReason());
        }
        
        JList<String> intruderList = new JList<>(intruderListModel);
        JScrollPane listScrollPane = new JScrollPane(intruderList);
        listScrollPane.setPreferredSize(new Dimension(300, 600));
        
        // Image panel
        JPanel imagePanel = new JPanel(new BorderLayout());
        JLabel imageLabel = new JLabel("Select an image from the list");
        imageLabel.setHorizontalAlignment(JLabel.CENTER);
        imagePanel.add(imageLabel, BorderLayout.CENTER);
        
        // Add selection listener
        intruderList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && intruderList.getSelectedIndex() != -1) {
                int index = intruderList.getSelectedIndex();
                IntruderImage selected = images.get(index);
                
                // Display the image
                try {
                    String imagePath = selected.getImagePath();
                    File imageFile = new File(imagePath);
                    
                    if (imageFile.exists() && imageFile.isFile()) {
                        ImageIcon icon = new ImageIcon(imagePath);
                        
                        // Scale image if needed
                        if (icon.getIconWidth() > 500) {
                            icon = new ImageIcon(icon.getImage().getScaledInstance(500, -1, Image.SCALE_SMOOTH));
                        }
                        
                        imageLabel.setIcon(icon);
                        imageLabel.setText(null);
                    } else {
                        imageLabel.setIcon(null);
                        imageLabel.setText("Image file not found: " + imagePath);
                    }
                } catch (Exception ex) {
                    imageLabel.setIcon(null);
                    imageLabel.setText("Error loading image: " + ex.getMessage());
                }
            }
        });
        
        // Add components to split pane
        splitPane.setLeftComponent(listScrollPane);
        splitPane.setRightComponent(imagePanel);
        splitPane.setDividerLocation(300);
        
        intruderDialog.add(splitPane, BorderLayout.CENTER);
        
        // Add close button
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> intruderDialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(closeButton);
        
        JButton clearButton = new JButton("Clear All Images");
        clearButton.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    intruderDialog,
                    "Are you sure you want to delete all intruder images?",
                    "Confirm Deletion",
                    JOptionPane.YES_NO_OPTION
            );
            
            if (confirm == JOptionPane.YES_OPTION) {
                boolean success = webcamService.clearIntruderImages(user);
                if (success) {
                    appendSystemMessage("✅ All intruder images cleared.");
                    intruderDialog.dispose();
                } else {
                    appendSystemMessage("❌ Failed to clear intruder images.");
                }
            }
        });
        
        buttonPanel.add(clearButton);
        intruderDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        intruderDialog.setVisible(true);
    }
    
    /**
     * Handles the secure notepad action
     */
    private void handleSecureNotepadAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Secure Notepad", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Create and show secure notepad dialog
        SecureNotepadDialog notepadDialog = new SecureNotepadDialog(this, currentLocker, lockerService);
        notepadDialog.setVisible(true);
        
        // Log access
        lockerService.logLockerAccess(currentLocker, "Accessed secure notepad");
        appendSystemMessage("📝 Accessed secure notepad.");
        
        // Update file list in case notes were saved
        updateFilesList();
    }
    
    /**
     * Handles the delete file action
     */
    private void handleDeleteFileAction() {
        if (currentLocker == null) {
            JOptionPane.showMessageDialog(this, "No locker is unlocked. Unlock a locker first.", 
                    "Delete Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedIndex = filesList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a file to delete.", 
                    "Delete Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String fileName = filesList.getSelectedValue();
        
        // Confirm deletion
        int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to delete the file '" + fileName + "'?\nThis action cannot be undone.", 
                "Confirm Deletion", 
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            boolean success = lockerService.deleteFileFromLocker(currentLocker, fileName);
            
            if (success) {
                appendSystemMessage("✅ File '" + fileName + "' deleted successfully.");
                lockerService.logLockerAccess(currentLocker, "Deleted file: " + fileName);
                updateFilesList(); // Refresh the files list
            } else {
                appendSystemMessage("❌ Failed to delete file. Please try again.");
            }
        }
    }
    
    /**
     * Cleanup resources.
     */
    private void cleanup() {
        autoLockTimer.stop();
        
        if (webcamService != null) {
            webcamService.releaseWebcam();
        }
    }
}