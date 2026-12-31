package org.skriptlang.skriptio.event;

import com.sun.net.httpserver.HttpExchange;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.IncomingRequest;
import org.skriptlang.skriptio.utility.web.WebServer;
import org.skriptlang.skriptio.utility.web.WebsiteSettings;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;

public class VisitWebsiteEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private final WebServer server;
    private final HttpExchange exchange;
    private final URI root;
    private final long maxRequestBodySize;
    private IncomingRequest request;
    private boolean cancelled;
    private int statusCode = -1;
    private boolean headersSent;

    public VisitWebsiteEvent(WebServer server, HttpExchange exchange, URI root) {
        this(server, exchange, root, WebsiteSettings.DEFAULT_MAX_REQUEST_BODY);
    }

    public VisitWebsiteEvent(WebServer server, HttpExchange exchange, URI root, long maxRequestBodySize) {
        super(true);
        this.server = server;
        this.exchange = exchange;
        this.root = root;
        this.maxRequestBodySize = maxRequestBodySize;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public WebServer getServer() {
        return server;
    }

    public HttpExchange getExchange() {
        return exchange;
    }

    public URI getHandlerRoot() {
        return root;
    }

    public IncomingRequest getRequest() {
        if (request == null) {
            request = new IncomingRequest(exchange, maxRequestBodySize);
        }
        return request;
    }

    public boolean isStatusCodeSet() {
        return statusCode != -1;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int code) {
        if (headersSent) {
            SkriptIO.error("Cannot change the status code after the response has started.");
            return;
        }
        if (code < 100 || code > 999) {
            SkriptIO.error("Invalid HTTP status code: " + code);
            return;
        }
        statusCode = code;
    }

    public boolean isHeadersSent() {
        return headersSent;
    }

    /**
     * Sends the response headers if they have not been sent yet.
     */
    public void sendResponseHeaders() throws IOException {
        if (headersSent) {
            return;
        }
        if (statusCode == -1) {
            statusCode = 200;
        }
        exchange.sendResponseHeaders(statusCode, 0);
        headersSent = true;
    }

    public OutputStream getResponseBody() throws IOException {
        sendResponseHeaders();
        return exchange.getResponseBody();
    }

    /**
     * Sends any missing headers and closes the exchange.
     */
    public void closeResponse() {
        try {
            sendResponseHeaders();
        } catch (IOException ex) {
            SkriptIO.error(ex);
        } finally {
            exchange.close();
        }
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

}
