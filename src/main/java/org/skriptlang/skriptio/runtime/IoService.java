package org.skriptlang.skriptio.runtime;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;

/**
 * Runs tasks on virtual threads and tracks active tasks so they can be canceled on close.
 */
public final class IoService implements AutoCloseable {

    private final ExecutorService executor = Executors.newThreadPerTaskExecutor(
            Thread.ofVirtual().name("skript-io-", 0).factory()
    );
    private final Set<Future<?>> activeTasks = ConcurrentHashMap.newKeySet();

    /**
     * Starts a task on a virtual thread.
     *
     * @return a future for the task
     */
    public Future<?> submit(Runnable task) {
        FutureTask<Void> future = new FutureTask<>(task, null);
        activeTasks.add(future);
        executor.execute(() -> {
            try {
                future.run();
            } finally {
                activeTasks.remove(future);
            }
        });
        return future;
    }

    /**
     * Cancels active tasks and shuts down the executor.
     */
    @Override
    public void close() {
        for (Future<?> task : activeTasks) {
            task.cancel(true);
        }
        activeTasks.clear();
        executor.shutdownNow();
    }

}
