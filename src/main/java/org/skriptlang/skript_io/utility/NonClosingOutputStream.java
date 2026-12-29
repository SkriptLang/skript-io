package org.skriptlang.skript_io.utility;

import org.jspecify.annotations.NonNull;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public final class NonClosingOutputStream extends FilterOutputStream {

    public NonClosingOutputStream(OutputStream out) {
        super(out);
    }

    @Override
    public void write(byte @NonNull [] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
    }

    @Override
    public void close() {
    }

}
