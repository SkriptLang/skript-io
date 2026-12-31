package org.skriptlang.skriptio.utility.web;

import com.sun.net.httpserver.HttpExchange;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skriptio.utility.Readable;

import java.io.Closeable;
import java.io.InputStream;
import java.net.URI;

/**
 * An HTTP request received by a website.
 */
public final class IncomingRequest implements Readable, Request, Closeable {

    private final HttpExchange exchange;
    private final InputStream body;

    public IncomingRequest(HttpExchange exchange) {
        this.exchange = exchange;
        this.body = new LimitedInputStream(exchange.getRequestBody(), WebServer.MAX_REQUEST_BODY);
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
        return exchange.getRequestURI();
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
