package com.securelocker.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for file-related operations.
 */
public class FileUtil {
    
    /**
     * Creates a directory if it doesn't exist.
     *
     * @param directoryPath The directory path
     * @return true if directory exists or was created, false otherwise
     */
    public static boolean createDirectory(String directoryPath) {
        File dir = new File(directoryPath);
        
        if (dir.exists()) {
            return dir.isDirectory();
        }
        
        return dir.mkdirs();
    }
    
    /**
     * Lists files in a directory.
     *
     * @param directoryPath The directory path
     * @return List of file names
     */
    public static List<String> listFiles(String directoryPath) {
        List<String> fileList = new ArrayList<>();
        File dir = new File(directoryPath);
        
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        fileList.add(file.getName());
                    }
                }
            }
        }
        
        return fileList;
    }
    
    /**
     * Copies a file.
     *
     * @param sourcePath The source file path
     * @param destinationPath The destination file path
     * @return true if copied successfully, false otherwise
     */
    public static boolean copyFile(String sourcePath, String destinationPath) {
        try {
            Path source = Paths.get(sourcePath);
            Path destination = Paths.get(destinationPath);
            
            // Create parent directories if they don't exist
            File destDir = destination.getParent().toFile();
            if (!destDir.exists()) {
                destDir.mkdirs();
            }
            
            // Copy file, replacing if exists
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            
            return true;
        } catch (IOException e) {
            System.err.println("Error copying file: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Deletes a file.
     *
     * @param filePath The file path
     * @return true if deleted successfully, false otherwise
     */
    public static boolean deleteFile(String filePath) {
        File file = new File(filePath);
        return file.exists() && file.isFile() && file.delete();
    }
}