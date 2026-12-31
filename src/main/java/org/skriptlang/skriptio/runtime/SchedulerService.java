package org.skriptlang.skriptio.runtime;

import org.bukkit.Bukkit;
import org.skriptlang.skriptio.SkriptIO;

/**
 * Schedules work on the main server thread.
 */
public final class SchedulerService {

    /**
     * Runs the task immediately when already on the main thread, otherwise schedules it with the Bukkit scheduler.
     */
    public void runOnMainThread(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(SkriptIO.getInstance(), task);
        }
    }

}
