package org.skriptlang.skriptio.format;

import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.NonClosingOutputStream;
import org.skriptlang.skriptio.utility.Readable;
import org.skriptlang.skriptio.utility.Writable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public abstract class Format<Type> {

    protected final String name;
    protected final String pattern;
    protected final Class<Type> type;

    protected Format(String name, Class<Type> type, String pattern) {
        this.name = name;
        this.type = type;
        this.pattern = pattern;
    }

    protected Format(String name, Class<Type> type) {
        this(name, type, name.toLowerCase(Locale.ROOT));
    }

    public final @Nullable Type from(Readable readable) {
        try (InputStream stream = readable.acquireReader()) {
            return from(stream);
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return null;
        }
    }

    protected abstract @Nullable Type from(InputStream stream) throws IOException;

    public final void to(Writable writable, @Nullable Object value) {
        if (value == null) {
            return;
        }
        if (!type.isInstance(value)) {
            SkriptIO.error("Cannot write " + value.getClass().getSimpleName()
                    + " using the " + name + " format (expected " + type.getSimpleName() + ").");
            return;
        }
        try {
            OutputStream stream = new NonClosingOutputStream(writable.acquireWriter());
            to(stream, type.cast(value));
            stream.flush();
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    protected abstract void to(OutputStream stream, Type value) throws IOException;

    @SuppressWarnings("unchecked")
    public FormatInfo<Type> getInfo() {
        FormatInfo<Type> info = new FormatInfo<>((Class<Format<Type>>) getClass(), name.toLowerCase(Locale.ROOT), this);
        info.user(pattern);
        return info;
    }

    public String getName() {
        return name;
    }

    public Class<Type> getType() {
        return type;
    }

    public Charset charset() {
        return StandardCharsets.UTF_8;
    }

}
