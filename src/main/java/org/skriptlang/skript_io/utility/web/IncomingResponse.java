package org.skriptlang.skript_io.utility.web;

import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript_io.SkriptIO;
import org.skriptlang.skript_io.utility.Readable;

import java.io.*;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public record IncomingResponse(HttpURLConnection exchange,
                               AtomicBoolean wasRead) implements Response, Readable, Closeable {

    public IncomingResponse(HttpURLConnection exchange) {
        this(exchange, new AtomicBoolean());
    }

    @Override
    public void close() {
        if (!wasRead.get() && exchange.getDoOutput()) {
            try (InputStream stream = acquireReader()) {
                // flush the stream
                while (stream.skip(Long.MAX_VALUE) == Long.MAX_VALUE);
            } catch (IOException ex) {
                SkriptIO.error(ex);
            }
        }
        exchange.disconnect();
    }

    @Override
    public @NotNull InputStream acquireReader() throws IOException {
        try {
            wasRead.set(true);
            return exchange.getInputStream();
        } catch (FileNotFoundException ex) {
            SkriptIO.error("Unable to connect to website '" + ex.getMessage() + "'");
            return new ByteArrayInputStream(new byte[0]);
        }
    }

    @Override
    public String readAll() {
        try (InputStream stream = acquireReader()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return null;
        }
    }

    @Override
    public int statusCode() {
        try {
            return exchange.getResponseCode();
        } catch (IOException ex) {
            return 500;
        }
    }

    @Override
    public String getMethod() {
        return exchange.getRequestMethod();
    }

    @Override
    public String getContentType() {
        return exchange.getContentType();
    }

    @Override
    public String getHeader(String header) {
        return exchange.getHeaderField(header);
    }

}
