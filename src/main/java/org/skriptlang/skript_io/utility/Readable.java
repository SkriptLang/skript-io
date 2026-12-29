package org.skriptlang.skript_io.utility;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript_io.SkriptIO;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public interface Readable extends Resource {

    static Readable simple(InputStream stream) {
        return new SimpleReadable(stream);
    }

    @NotNull
    InputStream acquireReader() throws IOException;

    default @Nullable String readAll() {
        try (InputStream stream = acquireReader()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return null;
        }
    }

}

record SimpleReadable(InputStream acquireReader) implements Readable {

}
