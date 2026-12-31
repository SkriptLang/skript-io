package org.skriptlang.skriptio.utility.web;

import com.sun.net.httpserver.HttpExchange;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.utility.Readable;

import java.io.Closeable;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * An HTTP request received by a website.
 */
public final class IncomingRequest implements Readable, Request, Closeable {

    private final HttpExchange exchange;
    private final InputStream body;

    public IncomingRequest(HttpExchange exchange, long maxRequestBodySize) {
        this.exchange = exchange;
        this.body = new LimitedInputStream(exchange.getRequestBody(), maxRequestBodySize);
    }

    public HttpExchange exchange() {
        return exchange;
    }

    @Override
    public @NotNull InputStream acquireReader() {
        return body;
    }

    @Override
    public URI getPath() {
        String rawPath = exchange.getRequestURI().getRawPath();
        if (rawPath == null || rawPath.isEmpty()) {
            rawPath = "/";
        }
        return URI.create(rawPath);
    }

    public @Nullable String getQuery() {
        return exchange.getRequestURI().getRawQuery();
    }

    public @Nullable String getQueryParameter(String name) {
        if (name == null) {
            return null;
        }
        String query = getQuery();
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            String key = separator < 0 ? pair : pair.substring(0, separator);
            if (!decode(key).equals(name)) {
                continue;
            }
            return decode(separator < 0 ? "" : pair.substring(separator + 1));
        }
        return null;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return value;
        }
    }

    @Override
    public String getSource() {
        return exchange.getRemoteAddress().getHostString();
    }

    @Override
    public String getMethod() {
        return exchange.getRequestMethod();
    }

    @Override
    public String getContentType() {
        return exchange.getRequestHeaders().getFirst("Content-Type");
    }

    @Override
    public String getHeader(String header) {
        if (header == null) {
            return null;
        }
        return exchange.getRequestHeaders().getFirst(header);
    }

    @Override
    public void close() {
        exchange.close();
    }

}
