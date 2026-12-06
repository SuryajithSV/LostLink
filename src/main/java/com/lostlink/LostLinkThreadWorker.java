package com.lostlink;

/**
 * SYLLABUS MODULE 5: Java Thread Basics & Concurrency
 * 
 * Demonstrates Core Java Threading:
 * 1. Implementing java.lang.Runnable interface.
 * 2. Creating and starting standard Java Thread objects: new Thread(runnable).start().
 * 3. Thread-safe shared counter using the synchronized keyword to prevent race conditions.
 * 4. Thread states: RUNNABLE, TIMED_WAITING (Thread.sleep), and TERMINATED.
 * 5. Naming threads via constructor for live thread identification in console output.
 */
public class LostLinkThreadWorker implements Runnable {

    // Shared resource across all concurrent worker threads
    private static int totalActionsProcessed = 0;

    private final String actionName;
    private final String userEmail;
    private final Runnable backgroundTask;

    public LostLinkThreadWorker(String actionName, String userEmail, Runnable backgroundTask) {
        this.actionName = actionName;
        this.userEmail = userEmail;
        this.backgroundTask = backgroundTask;
    }

    /**
     * SYNCHRONIZED METHOD (Thread Safety & Concurrency):
     * Prevents race conditions when multiple concurrent HTTP requests trigger
     * background audit workers simultaneously.
     */
    public static synchronized int incrementProcessedCount() {
        return ++totalActionsProcessed;
    }

    public static synchronized int getTotalActionsProcessed() {
        return totalActionsProcessed;
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        int taskNumber = incrementProcessedCount();

        // 1. Thread State: RUNNABLE
        System.out.printf("[JAVA THREAD] [%s] State: RUNNABLE | Task #%d: '%s' triggered by [%s]%n",
                threadName, taskNumber, actionName, (userEmail != null ? userEmail : "SYSTEM"));

        try {
            // Execute background action (e.g. logging, metric update)
            if (backgroundTask != null) {
                backgroundTask.run();
            }

            // 2. Thread State: TIMED_WAITING (Thread.sleep)
            Thread.sleep(120);

            // 3. Thread State: Completing execution -> TERMINATED
            System.out.printf("[JAVA THREAD] [%s] State: TERMINATING | Task #%d: '%s' finished successfully.%n",
                    threadName, taskNumber, actionName);
        } catch (InterruptedException e) {
            System.err.printf("[JAVA THREAD] [%s] Interrupted: %s%n", threadName, e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Helper method to spawn, configure, and start a basic Java Thread.
     */
    public static Thread executeAsync(String actionName, String userEmail, Runnable backgroundTask) {
        LostLinkThreadWorker worker = new LostLinkThreadWorker(actionName, userEmail, backgroundTask);
        Thread thread = new Thread(worker, "LostLink-Worker-" + (System.currentTimeMillis() % 10000));
        thread.start();
        return thread;
    }
}

