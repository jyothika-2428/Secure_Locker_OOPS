package com.securelocker.ui.swing;

import com.securelocker.model.User;
import com.securelocker.service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Registration screen using Swing UI.
 */
public class SwingRegisterView extends JFrame {
    private final UserService userService;
    private final JFrame parentFrame;
    
    // UI components
    private JPanel contentPane;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private JTextField nameField;
    private JTextField emailField;
    private JButton registerButton;
    private JButton cancelButton;
    
    /**
     * Creates the registration screen.
     *
     * @param userService The user service
     * @param parentFrame The parent frame (login screen)
     */
    public SwingRegisterView(UserService userService, JFrame parentFrame) {
        this.userService = userService;
        this.parentFrame = parentFrame;
        
        initUI();
    }
    
    /**
     * Initializes the UI components.
     */
    private void initUI() {
        setTitle("Secure Locker - Register");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(500, 400);
        setLocationRelativeTo(null);
        
        contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(20, 20, 20, 20));
        contentPane.setLayout(new BorderLayout(10, 10));
        setContentPane(contentPane);
        
        // Title
        JLabel titleLabel = new JLabel("Create Account");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        contentPane.add(titleLabel, BorderLayout.NORTH);
        
        // Registration form panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        
        // Username field
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Username:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        usernameField = new JTextField(20);
        formPanel.add(usernameField, gbc);
        
        // Password field
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Password:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        passwordField = new JPasswordField(20);
        formPanel.add(passwordField, gbc);
        
        // Confirm password field
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Confirm Password:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        confirmPasswordField = new JPasswordField(20);
        formPanel.add(confirmPasswordField, gbc);
        
        // Name field
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Full Name:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        nameField = new JTextField(20);
        formPanel.add(nameField, gbc);
        
        // Email field
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Email:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        emailField = new JTextField(20);
        formPanel.add(emailField, gbc);
        
        contentPane.add(formPanel, BorderLayout.CENTER);
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        
        registerButton = new JButton("Register");
        registerButton.addActionListener(this::register);
        
        cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(this::cancel);
        
        buttonPanel.add(registerButton);
        buttonPanel.add(cancelButton);
        
        contentPane.add(buttonPanel, BorderLayout.SOUTH);
        
        // Set default button for Enter key
        getRootPane().setDefaultButton(registerButton);
        
        // Close handler - restore parent visibility
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                parentFrame.setVisible(true);
            }
        });
    }
    
    /**
     * Handles registration action.
     *
     * @param e The action event
     */
    private void register(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        
        // Validate inputs
        if (username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Username, password, and confirm password are required.",
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this,
                    "Passwords do not match.",
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this,
                    "Password must be at least 6 characters long.",
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Use username as name if name is blank
        if (name.isEmpty()) {
            name = username;
        }
        
        // Register user
        User user = userService.createUser(username, password, name, email);
        
        if (user != null) {
            JOptionPane.showMessageDialog(this,
                    "Registration successful! You can now log in.",
                    "Registration Complete",
                    JOptionPane.INFORMATION_MESSAGE);
            
            // Close register window and show login
            parentFrame.setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Registration failed. Username may already be taken.",
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Handles cancel action.
     *
     * @param e The action event
     */
    private void cancel(ActionEvent e) {
        // Show login screen again
        parentFrame.setVisible(true);
        dispose();
    }
}