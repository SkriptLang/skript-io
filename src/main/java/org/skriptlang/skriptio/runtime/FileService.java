package org.skriptlang.skriptio.runtime;

import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.file.FileController;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps track of open files and the file stack for each event.
 */
public final class FileService {

    private final EventContexts contexts;
    private final Map<File, FileController> controllers = new HashMap<>();

    FileService(EventContexts contexts) {
        this.contexts = contexts;
    }

    /**
     * Returns the open controller for the file, or opens a new one.
     */
    public FileController open(@NotNull File file, int mode) {
        synchronized (controllers) {
            FileController existing = controllers.get(file);
            if (existing != null && existing.isOpen()) {
                return existing;
            }
            FileController controller = new FileController(file, closed -> {
                synchronized (controllers) {
                    controllers.remove(file, closed);
                }
            });
            controllers.put(file, controller);
            return controller;
        }
    }

    /**
     * Pushes a controller onto the event's file stack.
     */
    public void push(Event event, @NotNull FileController controller) {
        contexts.get(event).pushFile(controller);
    }

    /**
     * Pops the top controller from the event's file stack.
     */
    public void pop(Event event) {
        EventContext context = contexts.find(event);
        if (context == null) {
            return;
        }
        context.popFile();
        contexts.releaseIfEmpty(event);
    }

    /**
     * Returns the controller at the top of the event's file stack, or null.
     */
    public @Nullable FileController current(Event event) {
        EventContext context = contexts.find(event);
        return context == null ? null : context.peekFile();
    }

    /**
     * Closes all open file controllers.
     */
    public void closeAll() {
        List<FileController> copy;
        synchronized (controllers) {
            copy = new ArrayList<>(controllers.values());
            controllers.clear();
        }
        for (FileController controller : copy) {
            try {
                controller.close();
            } catch (IOException ex) {
                SkriptIO.error(ex);
            }
        }
    }

}
