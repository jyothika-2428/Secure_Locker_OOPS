package com.securelocker.service;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/**
 * Service for categorizing files based on their extensions.
 */
public class FileCategoryService {
    
    // Define file categories and their extensions
    private static final Map<String, Set<String>> CATEGORY_EXTENSIONS = new HashMap<>();
    
    static {
        // Document files
        Set<String> documentExtensions = new HashSet<>();
        documentExtensions.add("pdf");
        documentExtensions.add("doc");
        documentExtensions.add("docx");
        documentExtensions.add("txt");
        documentExtensions.add("rtf");
        documentExtensions.add("odt");
        documentExtensions.add("xls");
        documentExtensions.add("xlsx");
        documentExtensions.add("ppt");
        documentExtensions.add("pptx");
        CATEGORY_EXTENSIONS.put("Documents", documentExtensions);
        
        // Image files
        Set<String> imageExtensions = new HashSet<>();
        imageExtensions.add("jpg");
        imageExtensions.add("jpeg");
        imageExtensions.add("png");
        imageExtensions.add("gif");
        imageExtensions.add("bmp");
        imageExtensions.add("tiff");
        imageExtensions.add("svg");
        imageExtensions.add("webp");
        CATEGORY_EXTENSIONS.put("Pictures", imageExtensions);
        
        // Audio files
        Set<String> audioExtensions = new HashSet<>();
        audioExtensions.add("mp3");
        audioExtensions.add("wav");
        audioExtensions.add("ogg");
        audioExtensions.add("flac");
        audioExtensions.add("aac");
        audioExtensions.add("wma");
        audioExtensions.add("m4a");
        CATEGORY_EXTENSIONS.put("Audio", audioExtensions);
        
        // Video files
        Set<String> videoExtensions = new HashSet<>();
        videoExtensions.add("mp4");
        videoExtensions.add("avi");
        videoExtensions.add("mkv");
        videoExtensions.add("mov");
        videoExtensions.add("wmv");
        videoExtensions.add("flv");
        videoExtensions.add("webm");
        CATEGORY_EXTENSIONS.put("Video", videoExtensions);
        
        // Compressed files
        Set<String> compressedExtensions = new HashSet<>();
        compressedExtensions.add("zip");
        compressedExtensions.add("rar");
        compressedExtensions.add("7z");
        compressedExtensions.add("tar");
        compressedExtensions.add("gz");
        CATEGORY_EXTENSIONS.put("Archives", compressedExtensions);
        
        // Code files
        Set<String> codeExtensions = new HashSet<>();
        codeExtensions.add("java");
        codeExtensions.add("py");
        codeExtensions.add("js");
        codeExtensions.add("html");
        codeExtensions.add("css");
        codeExtensions.add("c");
        codeExtensions.add("cpp");
        codeExtensions.add("php");
        codeExtensions.add("xml");
        codeExtensions.add("json");
        CATEGORY_EXTENSIONS.put("Code", codeExtensions);
    }
    
    /**
     * Determines the category of a file based on its extension.
     *
     * @param filename The name of the file
     * @return The category (Documents, Pictures, Audio, Video, Archives, Code, or Other)
     */
    public String categorizeFile(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "Other";
        }
        
        // Extract file extension
        String extension = getFileExtension(filename).toLowerCase();
        
        // Check each category
        for (Map.Entry<String, Set<String>> entry : CATEGORY_EXTENSIONS.entrySet()) {
            if (entry.getValue().contains(extension)) {
                return entry.getKey();
            }
        }
        
        // If no match found
        return "Other";
    }
    
    /**
     * Gets all available categories.
     *
     * @return Array of category names
     */
    public String[] getAllCategories() {
        Set<String> categories = new HashSet<>(CATEGORY_EXTENSIONS.keySet());
        categories.add("Other"); // Add the default "Other" category
        return categories.toArray(new String[0]);
    }
    
    /**
     * Gets the file extension from a filename.
     *
     * @param filename The filename
     * @return The extension (without the dot) or an empty string if no extension
     */
    private String getFileExtension(String filename) {
        int lastDotPos = filename.lastIndexOf('.');
        if (lastDotPos > 0 && lastDotPos < filename.length() - 1) {
            return filename.substring(lastDotPos + 1);
        }
        return "";
    }
}