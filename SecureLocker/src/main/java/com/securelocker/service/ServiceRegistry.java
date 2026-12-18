package com.securelocker.service;

/**
 * Registry for all application services to avoid circular dependencies.
 */
public class ServiceRegistry {
    private final DatabaseService databaseService;
    private final UserService userService;
    private final LockerService lockerService;
    private final WebcamService webcamService;
    private final FileCategoryService fileCategoryService;
    
    /**
     * Creates a service registry with all application services.
     */
    public ServiceRegistry() {
        System.out.println("Creating service registry...");
        
        // Initialize all services in dependency order
        System.out.println("Creating database service...");
        this.databaseService = new DatabaseService();
        this.databaseService.setServiceRegistry(this);
        
        System.out.println("Creating user service...");
        this.userService = new UserService(databaseService);
        
        System.out.println("Creating file category service...");
        this.fileCategoryService = new FileCategoryService();
        
        System.out.println("Creating locker service...");
        this.lockerService = new LockerService(databaseService);
        this.lockerService.setFileCategoryService(fileCategoryService);
        
        System.out.println("Creating webcam service...");
        this.webcamService = new WebcamService(databaseService);
        
        // Initialize the database
        System.out.println("Initializing database...");
        boolean dbInitialized = this.databaseService.initialize();
        System.out.println("Database initialized: " + dbInitialized);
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
     * Gets the user service.
     *
     * @return The user service
     */
    public UserService getUserService() {
        return userService;
    }
    
    /**
     * Gets the locker service.
     *
     * @return The locker service
     */
    public LockerService getLockerService() {
        return lockerService;
    }
    
    /**
     * Gets the webcam service.
     *
     * @return The webcam service
     */
    public WebcamService getWebcamService() {
        return webcamService;
    }
    
    /**
     * Gets the file category service.
     *
     * @return The file category service
     */
    public FileCategoryService getFileCategoryService() {
        return fileCategoryService;
    }
}