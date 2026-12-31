package org.skriptlang.skriptio.utility.web;

import org.jspecify.annotations.NonNull;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Stops reading when the stream exceeds a byte limit.
 */
public final class LimitedInputStream extends FilterInputStream {

    private final long limit;
    private long count;

    public LimitedInputStream(InputStream in, long limit) {
        super(in);
        this.limit = limit;
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        if (value == -1) {
            return -1;
        }
        count++;
        checkLimit();
        return value;
    }

    @Override
    public int read(byte @NonNull [] bytes, int offset, int length) throws IOException {
        int read = super.read(bytes, offset, length);
        if (read == -1) {
            return -1;
        }
        count += read;
        checkLimit();
        return read;
    }

    private void checkLimit() throws IOException {
        if (count > limit) {
            throw new IOException("Request body is too large.");
        }
    }

}
