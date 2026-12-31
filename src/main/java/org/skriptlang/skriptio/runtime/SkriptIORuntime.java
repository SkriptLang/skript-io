package org.skriptlang.skriptio.runtime;

/**
 * Holds the state used while skript-io is running.
 * Created when the plugin is enabled and closed when it is disabled or reloaded.
 */
public final class SkriptIORuntime implements AutoCloseable {

    private final IoService io = new IoService();
    private final SchedulerService scheduler = new SchedulerService();
    private final EventContexts contexts = new EventContexts();
    private final FileService files = new FileService(contexts);
    private final WebService web = new WebService(contexts);

    /**
     * Returns the service that runs tasks on virtual threads.
     */
    public IoService io() {
        return io;
    }

    /**
     * Returns the service that schedules work on the main server thread.
     */
    public SchedulerService scheduler() {
        return scheduler;
    }

    /**
     * Returns the service that manages open files.
     */
    public FileService files() {
        return files;
    }

    /**
     * Returns the service that manages websites, web requests, and web responses.
     */
    public WebService web() {
        return web;
    }

    /**
     * Closes web resources, open files, io tasks, and event contexts.
     */
    @Override
    public void close() {
        web.closeAll();
        files.closeAll();
        io.close();
        contexts.clear();
    }

}
