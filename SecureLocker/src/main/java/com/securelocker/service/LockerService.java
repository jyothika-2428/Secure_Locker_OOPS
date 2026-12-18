package com.securelocker.service;

import com.securelocker.model.AccessLog;
import com.securelocker.model.Locker;
import com.securelocker.model.User;
import com.securelocker.util.FileUtil;
import com.securelocker.util.SecurityUtil;

import java.io.File;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for locker-related operations.
 */
public class LockerService {
    private final DatabaseService databaseService;
    private FileCategoryService fileCategoryService;
    private static final String LOCKERS_DIR = System.getProperty("user.home") + "/.securelocker/lockers/";
    
    public LockerService(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }
    
    /**
     * Sets the file category service.
     * 
     * @param fileCategoryService The file category service
     */
    public void setFileCategoryService(FileCategoryService fileCategoryService) {
        this.fileCategoryService = fileCategoryService;
    }
    
    /**
     * Creates a new locker.
     *
     * @param user The user
     * @param name The locker name
     * @param password The locker password
     * @return The new locker if successful, null otherwise
     */
    public Locker createLocker(User user, String name, String password) {
        // Check if locker with same name already exists
        if (getLockerByName(user, name) != null) {
            return null;
        }
        
        try {
            // Generate salt and hash password
            String salt = SecurityUtil.generateSalt();
            String passwordHash = SecurityUtil.hashPassword(password, salt);
            
            // Create new locker
            Locker locker = new Locker(user.getId(), name, passwordHash, salt);
            
            // Add locker to database
            int lockerId = databaseService.addLocker(locker);
            if (lockerId > 0) {
                locker.setId(lockerId);
                
                // Create locker directory
                String lockerDir = LOCKERS_DIR + lockerId;
                FileUtil.createDirectory(lockerDir);
                
                // Add to user's lockers list
                user.addLocker(locker);
                
                // Log creation
                logLockerAccess(locker, "Created locker");
                
                return locker;
            }
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("Error creating locker: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Gets a locker by name for a specific user.
     *
     * @param user The user
     * @param name The locker name
     * @return The locker if found, null otherwise
     */
    public Locker getLockerByName(User user, String name) {
        List<Locker> lockers = getUserLockers(user);
        
        for (Locker locker : lockers) {
            if (locker.getName().equals(name)) {
                return locker;
            }
        }
        
        return null;
    }
    
    /**
     * Gets all lockers for a user.
     *
     * @param user The user
     * @return List of Locker objects
     */
    public List<Locker> getUserLockers(User user) {
        return databaseService.getLockersByUserId(user.getId());
    }
    
    /**
     * Verifies a locker password.
     *
     * @param locker The locker
     * @param password The password to verify
     * @return true if password is correct, false otherwise
     */
    public boolean verifyLockerPassword(Locker locker, String password) {
        try {
            return SecurityUtil.verifyPassword(password, locker.getPasswordHash(), locker.getSalt());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("Error verifying locker password: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Adds a file to a locker.
     *
     * @param locker The locker
     * @param filePath The file path
     * @return true if file was added successfully, false otherwise
     */
    public boolean addFileToLocker(Locker locker, String filePath) {
        File sourceFile = new File(filePath);
        if (!sourceFile.exists() || !sourceFile.isFile()) {
            return false;
        }
        
        // Get the category for this file
        String category = "Other";
        if (fileCategoryService != null) {
            category = fileCategoryService.categorizeFile(sourceFile.getName());
        }
        
        String lockerDir = LOCKERS_DIR + locker.getId();
        
        // Create category directory if it doesn't exist
        String categoryDir = lockerDir + "/" + category;
        FileUtil.createDirectory(categoryDir);
        
        // Destination is now inside the category directory
        String destPath = categoryDir + "/" + sourceFile.getName();
        
        // Log the category
        System.out.println("Categorizing file '" + sourceFile.getName() + "' as: " + category);
        
        return FileUtil.copyFile(filePath, destPath);
    }
    
    /**
     * Exports a file from a locker.
     *
     * @param locker The locker
     * @param fileName The file name
     * @param destDir The destination directory
     * @return true if file was exported successfully, false otherwise
     */
    public boolean exportFileFromLocker(Locker locker, String fileName, String destDir) {
        String lockerDir = LOCKERS_DIR + locker.getId();
        
        // Try to find the file in each category directory
        File fileToExport = findFileInLocker(locker, fileName);
        if (fileToExport == null || !fileToExport.exists() || !fileToExport.isFile()) {
            System.out.println("File not found in locker: " + fileName);
            return false;
        }
        
        String destPath = destDir + "/" + fileName;
        System.out.println("Exporting file from: " + fileToExport.getAbsolutePath() + " to: " + destPath);
        
        return FileUtil.copyFile(fileToExport.getAbsolutePath(), destPath);
    }
    
    /**
     * Finds a file in the locker by searching all category directories.
     *
     * @param locker The locker
     * @param fileName The file name to find
     * @return The File object if found, null otherwise
     */
    private File findFileInLocker(Locker locker, String fileName) {
        String lockerDir = LOCKERS_DIR + locker.getId();
        File lockerDirFile = new File(lockerDir);
        
        // If the locker directory doesn't exist or isn't a directory, return null
        if (!lockerDirFile.exists() || !lockerDirFile.isDirectory()) {
            return null;
        }
        
        // Get all category directories
        File[] categoryDirs = lockerDirFile.listFiles(File::isDirectory);
        if (categoryDirs == null) {
            return null;
        }
        
        // Search each category directory for the file
        for (File categoryDir : categoryDirs) {
            File file = new File(categoryDir, fileName);
            if (file.exists() && file.isFile()) {
                return file;
            }
        }
        
        // Check if file exists directly in the locker directory (for backward compatibility)
        File file = new File(lockerDir, fileName);
        if (file.exists() && file.isFile()) {
            return file;
        }
        
        return null;
    }
    
    /**
     * Gets all files in a locker.
     *
     * @param locker The locker
     * @return List of file names
     */
    public List<String> getLockerFiles(Locker locker) {
        String lockerDir = LOCKERS_DIR + locker.getId();
        File lockerDirFile = new File(lockerDir);
        
        List<String> allFiles = new ArrayList<>();
        
        if (!lockerDirFile.exists() || !lockerDirFile.isDirectory()) {
            return allFiles; // Return empty list if locker directory doesn't exist
        }
        
        // Get all category directories
        File[] categoryDirs = lockerDirFile.listFiles(File::isDirectory);
        if (categoryDirs != null) {
            // For each category directory
            for (File categoryDir : categoryDirs) {
                String category = categoryDir.getName();
                
                // Get all files in this category
                File[] files = categoryDir.listFiles(File::isFile);
                if (files != null) {
                    for (File file : files) {
                        // Add category to file name for display
                        allFiles.add("[" + category + "] " + file.getName());
                    }
                }
            }
        }
        
        // Also check for files directly in the locker directory (backward compatibility)
        File[] rootFiles = lockerDirFile.listFiles(File::isFile);
        if (rootFiles != null) {
            for (File file : rootFiles) {
                allFiles.add(file.getName()); // No category label for files in root
            }
        }
        
        return allFiles;
    }
    
    /**
     * Logs locker access.
     *
     * @param locker The locker
     * @param action The action description
     * @return The created AccessLog if successful, null otherwise
     */
    public AccessLog logLockerAccess(Locker locker, String action) {
        AccessLog accessLog = new AccessLog(locker.getId(), action, LocalDateTime.now());
        
        int logId = databaseService.addAccessLog(accessLog);
        if (logId > 0) {
            accessLog.setId(logId);
            return accessLog;
        }
        
        return null;
    }
    
    /**
     * Gets all access logs for a locker.
     *
     * @param locker The locker
     * @return List of AccessLog objects
     */
    public List<AccessLog> getLockerAccessLogs(Locker locker) {
        return databaseService.getAccessLogsByLockerId(locker.getId());
    }
    
    /**
     * Deletes a locker and all its contents.
     *
     * @param locker The locker
     * @return true if locker was deleted successfully, false otherwise
     */
    public boolean deleteLocker(Locker locker) {
        // Delete files
        String lockerDir = LOCKERS_DIR + locker.getId();
        File lockerDirFile = new File(lockerDir);
        if (lockerDirFile.exists() && lockerDirFile.isDirectory()) {
            // Delete all category directories and their files
            File[] categoryDirs = lockerDirFile.listFiles(File::isDirectory);
            if (categoryDirs != null) {
                for (File categoryDir : categoryDirs) {
                    // Delete all files in this category
                    File[] files = categoryDir.listFiles();
                    if (files != null) {
                        for (File file : files) {
                            file.delete();
                        }
                    }
                    // Delete the empty category directory
                    categoryDir.delete();
                }
            }
            
            // Delete any remaining files in the locker root directory
            File[] rootFiles = lockerDirFile.listFiles(File::isFile);
            if (rootFiles != null) {
                for (File file : rootFiles) {
                    file.delete();
                }
            }
            
            // Delete the empty locker directory
            lockerDirFile.delete();
        }
        
        // Delete from database
        return databaseService.deleteLocker(locker.getId());
    }
    
    /**
     * Gets the database service.
     *
     * @return The database service
     */
    public DatabaseService getDatabaseService() {
        return databaseService;
    }
    
    /**
     * Deletes a file from a locker.
     *
     * @param locker The locker
     * @param fileName The file name to delete (may include category in format "[Category] filename.ext")
     * @return true if file was deleted successfully, false otherwise
     */
    public boolean deleteFileFromLocker(Locker locker, String fileName) {
        // Check if file name contains category
        String actualFileName = fileName;
        String category = null;
        
        if (fileName.startsWith("[") && fileName.contains("]")) {
            int closeBracketIdx = fileName.indexOf("]");
            category = fileName.substring(1, closeBracketIdx);
            actualFileName = fileName.substring(closeBracketIdx + 2); // Skip "] " to get the actual file name
        }
        
        String lockerDir = LOCKERS_DIR + locker.getId();
        File fileToDelete = null;
        
        if (category != null) {
            // Look in the specific category directory
            String categoryPath = lockerDir + "/" + category;
            fileToDelete = new File(categoryPath, actualFileName);
        } else {
            // Search in all categories
            fileToDelete = findFileInLocker(locker, actualFileName);
        }
        
        if (fileToDelete != null && fileToDelete.exists() && fileToDelete.isFile()) {
            // Log deletion
            logLockerAccess(locker, "Deleted file: " + actualFileName);
            
            // Delete the file
            return fileToDelete.delete();
        }
        
        return false;
    }
}