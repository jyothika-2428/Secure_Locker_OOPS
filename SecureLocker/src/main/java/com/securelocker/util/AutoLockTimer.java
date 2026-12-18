package com.securelocker.util;

import java.util.Timer;
import java.util.TimerTask;

/**
 * Timer for auto-locking lockers after inactivity.
 */
public class AutoLockTimer {
    private Timer timer;
    private final Runnable onTimeout;
    private final int timeoutSeconds;
    
    /**
     * Creates a new auto-lock timer.
     *
     * @param onTimeout Runnable to execute when timer expires
     * @param timeoutMinutes Timeout in minutes
     */
    public AutoLockTimer(Runnable onTimeout, int timeoutMinutes) {
        this.onTimeout = onTimeout;
        this.timeoutSeconds = timeoutMinutes * 60;
        this.timer = new Timer(true);
    }
    
    /**
     * Resets the timer.
     */
    public void reset() {
        stop();
        
        timer = new Timer(true);
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                onTimeout.run();
            }
        }, timeoutSeconds * 1000);
    }
    
    /**
     * Stops the timer.
     */
    public void stop() {
        if (timer != null) {
            timer.cancel();
            timer.purge();
        }
    }
}
