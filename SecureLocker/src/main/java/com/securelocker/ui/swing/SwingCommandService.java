package com.securelocker.ui.swing;

import com.securelocker.model.Locker;
import com.securelocker.service.CommandService;
import com.securelocker.service.LockerService;
import com.securelocker.service.UserService;
import com.securelocker.service.WebcamService;

/**
 * Implementation of CommandService for Swing UI.
 */
public class SwingCommandService extends CommandService {
    
    /**
     * Creates a new SwingCommandService.
     *
     * @param mainView The main view
     * @param userService The user service
     * @param lockerService The locker service
     * @param webcamService The webcam service
     */
    public SwingCommandService(SwingMainView mainView, UserService userService, LockerService lockerService, WebcamService webcamService) {
        super(mainView, userService, lockerService, webcamService);
    }
    
    /**
     * Processes a command in the Swing UI context.
     *
     * @param command The command text
     */
    public void processCommand(String command) {
        processCommand(command, null);
    }
}