package org.skriptlang.skriptio.utility.web;

import com.sun.net.httpserver.HttpExchange;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.utility.Writable;

import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * The response sent back to a website visitor.
 */
public record OutgoingResponse(VisitWebsiteEvent event, HttpExchange exchange)
        implements Writable, Closeable, MutableResponse {

    @Override
    public String getMethod() {
        return exchange.getRequestMethod();
    }

    @Override
    public String getContentType() {
        return exchange.getResponseHeaders().getFirst("Content-Type");
    }

    @Override
    public void setContentType(String type) {
        setHeader("Content-Type", type);
    }

    @Override
    public String getHeader(String header) {
        if (header == null) {
            return null;
        }
        List<String> values = exchange.getResponseHeaders().get(header);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.getFirst();
    }

    @Override
    public void setHeader(String header, String value) {
        if (header == null || header.isBlank()) {
            return;
        }
        if (event.isHeadersSent()) {
            SkriptIO.error("Cannot change headers after the response has started.");
            return;
        }
        exchange.getResponseHeaders().set(header, String.valueOf(value));
    }

    @Override
    public void removeHeader(String header) {
        if (header == null || header.isBlank()) {
            return;
        }
        if (event.isHeadersSent()) {
            SkriptIO.error("Cannot change headers after the response has started.");
            return;
        }
        exchange.getResponseHeaders().remove(header);
    }

    @Override
    public void clear() {
        if (event.isHeadersSent()) {
            SkriptIO.error("Cannot clear a response that has already started.");
        }
    }

    @Override
    public void close() {
        event.closeResponse();
    }

    @Override
    public @NotNull OutputStream acquireWriter() throws IOException {
        return event.getResponseBody();
    }

    @Override
    public int statusCode() {
        return event.getStatusCode();
    }

    @Override
    public void setStatusCode(int status) {
        event.setStatusCode(status);
    }

}
