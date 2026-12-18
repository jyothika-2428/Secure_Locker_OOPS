package com.securelocker.ui.swing;

import com.securelocker.model.User;
import com.securelocker.service.ServiceRegistry;
import com.securelocker.service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Login screen using Swing UI.
 */
public class SwingLoginView extends JFrame {
    private final UserService userService;
    
    // UI components
    private JPanel contentPane;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton registerButton;
    
    /**
     * Creates the login screen.
     *
     * @param userService The user service
     */
    public SwingLoginView(UserService userService) {
        this.userService = userService;
        
        initUI();
    }
    
    /**
     * Initializes the UI components.
     */
    private void initUI() {
        setTitle("Secure Locker - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        
        contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(20, 20, 20, 20));
        contentPane.setLayout(new BorderLayout(10, 10));
        setContentPane(contentPane);
        
        // Title
        JLabel titleLabel = new JLabel("Secure Locker");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        contentPane.add(titleLabel, BorderLayout.NORTH);
        
        // Login form panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        
        // Username field
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Username:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        usernameField = new JTextField(15);
        formPanel.add(usernameField, gbc);
        
        // Password field
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        formPanel.add(new JLabel("Password:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        passwordField = new JPasswordField(15);
        formPanel.add(passwordField, gbc);
        
        contentPane.add(formPanel, BorderLayout.CENTER);
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        
        loginButton = new JButton("Login");
        loginButton.addActionListener(this::login);
        
        registerButton = new JButton("Register");
        registerButton.addActionListener(this::showRegisterView);
        
        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);
        
        contentPane.add(buttonPanel, BorderLayout.SOUTH);
        
        // Set default button for Enter key
        getRootPane().setDefaultButton(loginButton);
    }
    
    /**
     * Handles login action.
     *
     * @param e The action event
     */
    private void login(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        
        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please enter both username and password.",
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Authenticate user
        User user = userService.authenticateUser(username, password);
        
        if (user != null) {
            // Get services from registry
            ServiceRegistry serviceRegistry = userService.getDatabaseService().getServiceRegistry();
            
            // Create main view
            SwingMainView mainView = new SwingMainView(
                    userService,
                    serviceRegistry.getLockerService(),
                    serviceRegistry.getWebcamService()
            );
            
            // Create command service
            SwingCommandService commandService = new SwingCommandService(
                    mainView,
                    userService,
                    serviceRegistry.getLockerService(),
                    serviceRegistry.getWebcamService()
            );
            
            mainView.setCommandService(commandService);
            mainView.setUser(user);
            
            // Show main view
            mainView.setVisible(true);
            
            // Close login window
            dispose();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Invalid username or password.",
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
            
            // Clear password field
            passwordField.setText("");
        }
    }
    
    /**
     * Shows the register view.
     *
     * @param e The action event
     */
    private void showRegisterView(ActionEvent e) {
        SwingRegisterView registerView = new SwingRegisterView(userService, this);
        registerView.setVisible(true);
        
        // Hide login window
        setVisible(false);
    }
}