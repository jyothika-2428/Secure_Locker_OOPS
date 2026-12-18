package com.securelocker.service;

import com.securelocker.model.AccessLog;
import com.securelocker.model.IntruderImage;
import com.securelocker.model.Locker;
import com.securelocker.model.User;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for database operations.
 */
public class DatabaseService {
    private static final String DB_PATH = System.getProperty("user.home") + "/.securelocker/";
    private static final String DB_FILE = "securelocker.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_PATH + DB_FILE;
    
    private ServiceRegistry serviceRegistry;
    
    /**
     * Sets the service registry.
     *
     * @param serviceRegistry The service registry
     */
    public void setServiceRegistry(ServiceRegistry serviceRegistry) {
        this.serviceRegistry = serviceRegistry;
    }
    
    /**
     * Gets the service registry.
     *
     * @return The service registry
     */
    public ServiceRegistry getServiceRegistry() {
        return serviceRegistry;
    }
    
    /**
     * Initializes the database.
     * 
     * @return true if initialization is successful, false otherwise
     */
    public boolean initialize() {
        System.out.println("Initializing database at: " + DB_URL);
        
        // Create database directory if it doesn't exist
        File dbDir = new File(DB_PATH);
        if (!dbDir.exists()) {
            boolean created = dbDir.mkdirs();
            System.out.println("Database directory created: " + created);
        }
        
        // Load JDBC driver
        try {
            System.out.println("Loading SQLite JDBC driver...");
            Class.forName("org.sqlite.JDBC");
            System.out.println("SQLite JDBC driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC driver not found: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
        
        // Create tables if they don't exist
        try (Connection conn = getConnection()) {
            System.out.println("Connected to database successfully");
            // Users table
            String createUsersTable = "CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT UNIQUE NOT NULL," +
                    "password_hash TEXT NOT NULL," +
                    "salt TEXT NOT NULL," +
                    "name TEXT," +
                    "email TEXT," +
                    "webcam_enabled INTEGER DEFAULT 1," +
                    "auto_lock_minutes INTEGER DEFAULT 5" +
                    ")";
            
            // Lockers table
            String createLockersTable = "CREATE TABLE IF NOT EXISTS lockers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "name TEXT NOT NULL," +
                    "password_hash TEXT NOT NULL," +
                    "salt TEXT NOT NULL," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "last_accessed TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id)" +
                    ")";
            
            // Access logs table
            String createAccessLogsTable = "CREATE TABLE IF NOT EXISTS access_logs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "locker_id INTEGER NOT NULL," +
                    "action TEXT NOT NULL," +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (locker_id) REFERENCES lockers(id)" +
                    ")";
            
            // Intruder images table
            String createIntruderImagesTable = "CREATE TABLE IF NOT EXISTS intruder_images (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "reason TEXT NOT NULL," +
                    "image_path TEXT NOT NULL," +
                    "captured_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id)" +
                    ")";
            
            Statement stmt = conn.createStatement();
            stmt.execute(createUsersTable);
            stmt.execute(createLockersTable);
            stmt.execute(createAccessLogsTable);
            stmt.execute(createIntruderImagesTable);
            
            return true;
        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Gets a connection to the database.
     *
     * @return The database connection
     * @throws SQLException If a database error occurs
     */
    private Connection getConnection() throws SQLException {
        try {
            System.out.println("Attempting to connect to database at: " + DB_URL);
            Connection conn = DriverManager.getConnection(DB_URL);
            System.out.println("Database connection established");
            return conn;
        } catch (SQLException e) {
            System.err.println("Failed to connect to database: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
    
    /**
     * Adds a user to the database.
     *
     * @param user The user to add
     * @return The generated user ID if successful, -1 otherwise
     */
    public int addUser(User user) {
        String sql = "INSERT INTO users (username, password_hash, salt, name, email, webcam_enabled, auto_lock_minutes) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPasswordHash());
            pstmt.setString(3, user.getSalt());
            pstmt.setString(4, user.getName());
            pstmt.setString(5, user.getEmail());
            pstmt.setInt(6, user.isWebcamEnabled() ? 1 : 0);
            pstmt.setInt(7, user.getAutoLockMinutes());
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error adding user: " + e.getMessage());
        }
        
        return -1;
    }
    
    /**
     * Gets a user by username.
     *
     * @param username The username
     * @return The user if found, null otherwise
     */
    public User getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setPasswordHash(rs.getString("password_hash"));
                user.setSalt(rs.getString("salt"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setWebcamEnabled(rs.getInt("webcam_enabled") == 1);
                user.setAutoLockMinutes(rs.getInt("auto_lock_minutes"));
                
                return user;
            }
        } catch (SQLException e) {
            System.err.println("Error getting user: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Updates user settings.
     *
     * @param user The user with updated settings
     * @return true if update successful, false otherwise
     */
    public boolean updateUserSettings(User user) {
        String sql = "UPDATE users SET name = ?, email = ?, webcam_enabled = ?, auto_lock_minutes = ? " +
                "WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, user.getName());
            pstmt.setString(2, user.getEmail());
            pstmt.setInt(3, user.isWebcamEnabled() ? 1 : 0);
            pstmt.setInt(4, user.getAutoLockMinutes());
            pstmt.setInt(5, user.getId());
            
            int affectedRows = pstmt.executeUpdate();
            
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error updating user settings: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Updates user password.
     *
     * @param userId The user ID
     * @param passwordHash The new password hash
     * @param salt The new salt
     * @return true if update successful, false otherwise
     */
    public boolean updateUserPassword(int userId, String passwordHash, String salt) {
        String sql = "UPDATE users SET password_hash = ?, salt = ? WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, passwordHash);
            pstmt.setString(2, salt);
            pstmt.setInt(3, userId);
            
            int affectedRows = pstmt.executeUpdate();
            
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error updating user password: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Adds a locker to the database.
     *
     * @param locker The locker to add
     * @return The generated locker ID if successful, -1 otherwise
     */
    public int addLocker(Locker locker) {
        String sql = "INSERT INTO lockers (user_id, name, password_hash, salt) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setInt(1, locker.getUserId());
            pstmt.setString(2, locker.getName());
            pstmt.setString(3, locker.getPasswordHash());
            pstmt.setString(4, locker.getSalt());
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error adding locker: " + e.getMessage());
        }
        
        return -1;
    }
    
    /**
     * Gets all lockers for a user.
     *
     * @param userId The user ID
     * @return List of Locker objects
     */
    public List<Locker> getLockersByUserId(int userId) {
        List<Locker> lockers = new ArrayList<>();
        String sql = "SELECT * FROM lockers WHERE user_id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Locker locker = new Locker();
                locker.setId(rs.getInt("id"));
                locker.setUserId(rs.getInt("user_id"));
                locker.setName(rs.getString("name"));
                locker.setPasswordHash(rs.getString("password_hash"));
                locker.setSalt(rs.getString("salt"));
                
                Timestamp created = rs.getTimestamp("created_at");
                Timestamp lastAccessed = rs.getTimestamp("last_accessed");
                
                locker.setCreatedAt(created != null ? created.toLocalDateTime() : LocalDateTime.now());
                locker.setLastAccessed(lastAccessed != null ? lastAccessed.toLocalDateTime() : LocalDateTime.now());
                
                lockers.add(locker);
            }
        } catch (SQLException e) {
            System.err.println("Error getting lockers: " + e.getMessage());
        }
        
        return lockers;
    }
    
    /**
     * Updates a locker's last accessed timestamp.
     *
     * @param lockerId The locker ID
     * @return true if update successful, false otherwise
     */
    public boolean updateLockerLastAccessed(int lockerId) {
        String sql = "UPDATE lockers SET last_accessed = CURRENT_TIMESTAMP WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, lockerId);
            
            int affectedRows = pstmt.executeUpdate();
            
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error updating locker last accessed: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Deletes a locker.
     *
     * @param lockerId The locker ID
     * @return true if deletion successful, false otherwise
     */
    public boolean deleteLocker(int lockerId) {
        // First delete access logs
        String deleteLogsSQL = "DELETE FROM access_logs WHERE locker_id = ?";
        
        // Then delete locker
        String deleteLockerSQL = "DELETE FROM lockers WHERE id = ?";
        
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            
            try (PreparedStatement deleteLogsPstmt = conn.prepareStatement(deleteLogsSQL);
                 PreparedStatement deleteLockerPstmt = conn.prepareStatement(deleteLockerSQL)) {
                
                deleteLogsPstmt.setInt(1, lockerId);
                deleteLogsPstmt.executeUpdate();
                
                deleteLockerPstmt.setInt(1, lockerId);
                int affectedRows = deleteLockerPstmt.executeUpdate();
                
                conn.commit();
                
                return affectedRows > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Error deleting locker: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Adds an access log entry.
     *
     * @param accessLog The access log to add
     * @return The generated log ID if successful, -1 otherwise
     */
    public int addAccessLog(AccessLog accessLog) {
        String sql = "INSERT INTO access_logs (locker_id, action, timestamp) VALUES (?, ?, ?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setInt(1, accessLog.getLockerId());
            pstmt.setString(2, accessLog.getAction());
            pstmt.setTimestamp(3, Timestamp.valueOf(accessLog.getTimestampDate()));
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error adding access log: " + e.getMessage());
        }
        
        return -1;
    }
    
    /**
     * Gets all access logs for a locker.
     *
     * @param lockerId The locker ID
     * @return List of AccessLog objects
     */
    public List<AccessLog> getAccessLogsByLockerId(int lockerId) {
        List<AccessLog> logs = new ArrayList<>();
        String sql = "SELECT * FROM access_logs WHERE locker_id = ? ORDER BY timestamp DESC";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, lockerId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                AccessLog log = new AccessLog();
                log.setId(rs.getInt("id"));
                log.setLockerId(rs.getInt("locker_id"));
                log.setAction(rs.getString("action"));
                
                Timestamp timestamp = rs.getTimestamp("timestamp");
                log.setTimestamp(timestamp != null ? timestamp.toLocalDateTime() : LocalDateTime.now());
                
                logs.add(log);
            }
        } catch (SQLException e) {
            System.err.println("Error getting access logs: " + e.getMessage());
        }
        
        return logs;
    }
    
    /**
     * Adds an intruder image record.
     *
     * @param intruderImage The intruder image to add
     * @return The generated image ID if successful, -1 otherwise
     */
    public int addIntruderImage(IntruderImage intruderImage) {
        String sql = "INSERT INTO intruder_images (user_id, reason, image_path, captured_at) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setInt(1, intruderImage.getUserId());
            pstmt.setString(2, intruderImage.getReason());
            pstmt.setString(3, intruderImage.getImagePath());
            pstmt.setTimestamp(4, Timestamp.valueOf(intruderImage.getCapturedAtDate()));
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error adding intruder image: " + e.getMessage());
        }
        
        return -1;
    }
    
    /**
     * Gets all intruder images for a user.
     *
     * @param userId The user ID
     * @return List of IntruderImage objects
     */
    public List<IntruderImage> getIntruderImagesByUserId(int userId) {
        List<IntruderImage> images = new ArrayList<>();
        String sql = "SELECT * FROM intruder_images WHERE user_id = ? ORDER BY captured_at DESC";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                IntruderImage image = new IntruderImage();
                image.setId(rs.getInt("id"));
                image.setUserId(rs.getInt("user_id"));
                image.setReason(rs.getString("reason"));
                image.setImagePath(rs.getString("image_path"));
                
                Timestamp capturedAt = rs.getTimestamp("captured_at");
                image.setCapturedAt(capturedAt != null ? capturedAt.toLocalDateTime() : LocalDateTime.now());
                
                images.add(image);
            }
        } catch (SQLException e) {
            System.err.println("Error getting intruder images: " + e.getMessage());
        }
        
        return images;
    }
    
    /**
     * Clears all intruder images for a user.
     *
     * @param userId The user ID
     * @return true if cleared successfully, false otherwise
     */
    public boolean clearIntruderImages(int userId) {
        String sql = "DELETE FROM intruder_images WHERE user_id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            
            pstmt.executeUpdate();
            
            return true;
        } catch (SQLException e) {
            System.err.println("Error clearing intruder images: " + e.getMessage());
            return false;
        }
    }
}