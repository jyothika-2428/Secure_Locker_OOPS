package com.securelocker.ui.swing;

import com.securelocker.model.Locker;
import com.securelocker.service.LockerService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * A secure notepad dialog for storing sensitive text like passwords.
 * The text is saved encrypted to the current locker.
 */
public class SecureNotepadDialog extends JDialog {
    private static final String NOTEPAD_FILENAME = "secure_notes.txt";
    
    private final JTextArea textArea;
    private final Locker locker;
    private final LockerService lockerService;
    private boolean textChanged = false;
    
    /**
     * Creates a new secure notepad dialog.
     * 
     * @param parent The parent frame
     * @param locker The current locker
     * @param lockerService The locker service
     */
    public SecureNotepadDialog(JFrame parent, Locker locker, LockerService lockerService) {
        super(parent, "Secure Notepad", true);
        this.locker = locker;
        this.lockerService = lockerService;
        
        setSize(600, 500);
        setLocationRelativeTo(parent);
        
        // Layout
        JPanel contentPane = new JPanel(new BorderLayout(10, 10));
        contentPane.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(contentPane);
        
        // Text area
        textArea = new JTextArea();
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textArea.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                textChanged = true;
            }
            
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                textChanged = true;
            }
            
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                textChanged = true;
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        contentPane.add(scrollPane, BorderLayout.CENTER);
        
        // Add info label
        JLabel infoLabel = new JLabel("This notepad is encrypted inside your locker. Perfect for storing passwords securely.");
        infoLabel.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 12));
        contentPane.add(infoLabel, BorderLayout.NORTH);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        
        JButton saveButton = new JButton("Save");
        saveButton.addActionListener(e -> saveNotes());
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> handleClose());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);
        contentPane.add(buttonPanel, BorderLayout.SOUTH);
        
        // Handle window closing
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleClose();
            }
        });
        
        // Load existing notes
        loadNotes();
    }
    
    /**
     * Loads notes from the locker.
     */
    private void loadNotes() {
        // Check if notes file exists in the locker
        boolean hasNotes = false;
        for (String file : lockerService.getLockerFiles(locker)) {
            if (file.endsWith(NOTEPAD_FILENAME)) {
                hasNotes = true;
                break;
            }
        }
        
        if (!hasNotes) {
            textArea.setText("# Secure Notes\n\nThis is your secure notepad for storing sensitive information like passwords.\n\nExample:\n- Email: user@example.com\n- Banking PIN: 1234\n- WiFi Password: securepassword123\n\nYour notes are encrypted inside your locker and can only be accessed with your locker password.");
            return;
        }
        
        // Export the notes file to a temporary location
        String tempDir = System.getProperty("java.io.tmpdir");
        boolean success = lockerService.exportFileFromLocker(locker, NOTEPAD_FILENAME, tempDir);
        
        if (success) {
            try {
                // Read the contents
                Path notesPath = Paths.get(tempDir, NOTEPAD_FILENAME);
                String content = new String(Files.readAllBytes(notesPath), StandardCharsets.UTF_8);
                textArea.setText(content);
                
                // Delete the temporary file
                Files.delete(notesPath);
                
                // Reset changed flag
                textChanged = false;
                
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, 
                        "Error loading notes: " + e.getMessage(), 
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    /**
     * Saves notes to the locker.
     */
    private void saveNotes() {
        try {
            // Create a temporary file
            String tempDir = System.getProperty("java.io.tmpdir");
            Path tempPath = Paths.get(tempDir, NOTEPAD_FILENAME);
            
            // Write the text content to the file
            Files.write(tempPath, textArea.getText().getBytes(StandardCharsets.UTF_8));
            
            // Add the file to the locker
            boolean success = lockerService.addFileToLocker(locker, tempPath.toString());
            
            // Delete the temporary file
            Files.delete(tempPath);
            
            if (success) {
                JOptionPane.showMessageDialog(this, 
                        "Notes saved successfully.", 
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                
                // Add to access log
                lockerService.logLockerAccess(locker, "Updated secure notes");
                
                // Reset changed flag
                textChanged = false;
            } else {
                JOptionPane.showMessageDialog(this, 
                        "Failed to save notes to locker.", 
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
            
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, 
                    "Error saving notes: " + e.getMessage(), 
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Handles window closing.
     */
    private void handleClose() {
        if (textChanged) {
            int result = JOptionPane.showConfirmDialog(this, 
                    "You have unsaved changes. Do you want to save before closing?", 
                    "Unsaved Changes", JOptionPane.YES_NO_CANCEL_OPTION);
            
            if (result == JOptionPane.YES_OPTION) {
                saveNotes();
                dispose();
            } else if (result == JOptionPane.NO_OPTION) {
                dispose();
            }
            // If CANCEL, do nothing
        } else {
            dispose();
        }
    }
}