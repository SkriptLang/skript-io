package org.skriptlang.skriptio.utility;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.format.Format;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public interface Writable extends Resource {

    static Writable simple(OutputStream stream) {
        return new SimpleWritable(stream);
    }

    static String format(Format<?> format, @Nullable Object source) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        Writable writable = new SimpleWritable(stream);
        format.to(writable, source);
        return stream.toString(format.charset());
    }

    default void write(String text) {
        try (OutputStream stream = new NonClosingOutputStream(acquireWriter())) {
            stream.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    default void clear() {
        try (OutputStream stream = new NonClosingOutputStream(acquireWriter())) {
            stream.write(new byte[0]);
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @NotNull
    OutputStream acquireWriter() throws IOException;

}

record SimpleWritable(OutputStream acquireWriter) implements Writable {

}
