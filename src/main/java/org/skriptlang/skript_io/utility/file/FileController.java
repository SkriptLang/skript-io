package org.skriptlang.skript_io.utility.file;

import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript_io.SkriptIO;
import org.skriptlang.skript_io.utility.NonClosingOutputStream;
import org.skriptlang.skript_io.utility.Readable;
import org.skriptlang.skript_io.utility.Resource;
import org.skriptlang.skript_io.utility.Writable;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class FileController implements Closeable, Resource, Readable, Writable {

    public static final int READ = 0x0001, WRITE = 0x0010;

    private static final Map<File, FileController> handlers = new HashMap<>();
    private static final Map<Event, Stack<FileController>> current = Collections.synchronizedMap(new WeakHashMap<>());

    protected final File file;
    protected volatile boolean open;
    private FileOutputStream output;
    private FileInputStream input;
    private boolean appending, closed;

    FileController(File file) {
        this.file = file;
        open = true;
    }

    public static @Nullable FileController currentSection(Event event) {
        synchronized (current) {
            Stack<FileController> stack = current.get(event);
            return stack == null ? null : stack.peek();
        }
    }

    public static void push(Event event, @NotNull FileController controller) {
        synchronized (current) {
            current.computeIfAbsent(event, ignored -> new Stack<>()).push(controller);
        }
    }

    public static void pop(Event event) {
        synchronized (current) {
            Stack<FileController> stack = current.get(event);
            if (stack == null) {
                return;
            }
            stack.pop();
            if (stack.isEmpty()) {
                current.remove(event);
            }
        }
    }

    public static FileController getController(@NotNull File file, int mode) {
        synchronized (handlers) {
            FileController existing = handlers.get(file);
            if (existing != null && existing.open) {
                return existing;
            }
            FileController controller = new FileController(file);
            handlers.put(file, controller);
            return controller;
        }
    }

    protected static void close(FileController controller) {
        if (controller == null) {
            return;
        }
        synchronized (handlers) {
            handlers.remove(controller.file, controller);
        }
    }

    public static long sizeOf(File file) {
        try {
            if (file == null) {
                return 0;
            }
            return Files.size(file.toPath());
        } catch (IOException ex) {
            return -1;
        }
    }

    public File getFile() {
        return file;
    }

    @Override
    public void close() throws IOException {
        closed = true;
        try {
            appending = false;
            if (output != null) {
                try {
                    output.flush();
                } finally {
                    output.close();
                    output = null;
                }
            }
            if (input != null) {
                try {
                    input.close();
                } finally {
                    input = null;
                }
            }
        } finally {
            open = false;
            FileController.close(this);
        }
    }

    @Override
    public int hashCode() {
        return file.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o instanceof File other) return this.file.equals(other);
        if (o instanceof URI uri) return file.toURI().equals(uri);
        if (!(o instanceof FileController that)) return false;
        return open == that.open && Objects.equals(file, that.file);
    }

    @Override
    public String toString() {
        return file.toString();
    }

    public void append(String text) {
        // the controller owns and closes the stream
        try (OutputStream stream = new NonClosingOutputStream(acquireWriter(true))) {
            stream.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @Override
    public @NotNull InputStream acquireReader() throws IOException {
        return acquireReader(true);
    }

    public void closeOutput() {
        appending = false;
        if (output != null) {
            try {
                output.flush();
                output.close();
            } catch (IOException ignored) {
            } finally {
                output = null;
            }
        }
    }

    public void closeInput() {
        if (input != null) {
            try {
                input.close();
            } catch (IOException ignored) {
            } finally {
                input = null;
            }
        }
    }

    public synchronized @NotNull InputStream acquireReader(boolean restart) throws IOException {
        if (closed) {
            SkriptIO.error("Tried to read a closed file (outside its file section).");
            throw new IOException("File closed.");
        }
        closeOutput();
        if (restart) {
            closeInput();
        }
        if (input == null) {
            input = new FileInputStream(file);
        }
        return input;
    }

    @Override
    public @NotNull OutputStream acquireWriter() throws IOException {
        return acquireWriter(false);
    }

    public synchronized @NotNull OutputStream acquireWriter(boolean append) throws IOException {
        if (closed) {
            SkriptIO.error("Tried to write to a closed file (outside its file section).");
            throw new IOException("File closed.");
        }
        closeInput();
        if (append && output != null) {
            return output;
        }
        closeOutput();
        output = new FileOutputStream(file, append);
        return output;
    }

    public URI getPath() {
        return file.toURI();
    }

    public boolean canRead() {
        return true;
    }

    public boolean canWrite() {
        return true;
    }

    public @Nullable String getLine(int line) {
        if (!canRead()) {
            return null;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(acquireReader()))) {
            String text = null;
            for (int i = 0; i <= line; i++) {
                text = reader.readLine();
                if (text == null) {
                    break;
                }
            }
            return text;
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return null;
        }
    }

}
