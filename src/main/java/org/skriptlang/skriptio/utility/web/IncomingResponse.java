package org.skriptlang.skriptio.utility.web;

import org.jetbrains.annotations.NotNull;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.Readable;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpResponse;

/**
 * A response received from a website.
 */
public final class IncomingResponse implements Response, Readable, Closeable {

    private final HttpResponse<InputStream> response;
    private final InputStream body;

    public IncomingResponse(HttpResponse<InputStream> response) {
        this.response = response;
        this.body = response.body();
    }

    @Override
    public @NotNull InputStream acquireReader() {
        return body;
    }

    @Override
    public void close() {
        try {
            body.close();
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @Override
    public int statusCode() {
        return response.statusCode();
    }

    @Override
    public String getMethod() {
        return response.request().method();
    }

    @Override
    public String getContentType() {
        return response.headers().firstValue("Content-Type").orElse(null);
    }

    @Override
    public String getHeader(String header) {
        if (header == null) {
            return null;
        }
        return response.headers().firstValue(header).orElse(null);
    }

}
