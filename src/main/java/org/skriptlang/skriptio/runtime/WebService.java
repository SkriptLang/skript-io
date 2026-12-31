package org.skriptlang.skriptio.runtime;

import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.IncomingResponse;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;
import org.skriptlang.skriptio.utility.web.WebServer;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps track of running websites and the request and response stacks for each event.
 */
public final class WebService {

    private final EventContexts contexts;
    private final Map<Integer, WebServer> servers = new HashMap<>();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    WebService(EventContexts contexts) {
        this.contexts = contexts;
    }

    /**
     * Sends the request and returns the response, or null if sending failed.
     */
    public @Nullable IncomingResponse send(OutgoingRequest request) {
        try {
            return request.send(client);
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return null;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            SkriptIO.error(ex);
            return null;
        }
    }

    /**
     * Returns the server running on the port, or null.
     */
    public @Nullable WebServer getServer(int port) {
        synchronized (servers) {
            return servers.get(port);
        }
    }

    /**
     * Returns the server for the port, creating one if needed.
     */
    public WebServer getOrCreateServer(int port) {
        synchronized (servers) {
            return servers.computeIfAbsent(port, WebServer::new);
        }
    }

    /**
     * Stops and removes the server on the port.
     */
    public void closeServer(int port) {
        WebServer server;
        synchronized (servers) {
            server = servers.remove(port);
        }
        if (server != null) {
            server.closeAll();
        }
    }

    /**
     * Pushes an outgoing request onto the event's request stack.
     */
    public void pushRequest(Event event, OutgoingRequest request) {
        contexts.get(event).pushOutgoingRequest(request);
    }

    /**
     * Returns the current outgoing request for the event, or null.
     */
    public @Nullable OutgoingRequest currentRequest(Event event) {
        EventContext context = contexts.find(event);
        return context == null ? null : context.peekOutgoingRequest();
    }

    /**
     * Pops the current outgoing request from the event's request stack.
     */
    public void popRequest(Event event) {
        EventContext context = contexts.find(event);
        if (context == null || context.peekOutgoingRequest() == null) {
            return;
        }
        context.popOutgoingRequest();
        contexts.releaseIfEmpty(event);
    }

    /**
     * Pushes an incoming response onto the event's response stack.
     */
    public void pushResponse(Event event, IncomingResponse response) {
        contexts.get(event).pushIncomingResponse(response);
    }

    /**
     * Returns the current incoming response for the event, or null.
     */
    public @Nullable IncomingResponse currentResponse(Event event) {
        EventContext context = contexts.find(event);
        return context == null ? null : context.peekIncomingResponse();
    }

    /**
     * Pops and closes the current incoming response for the event.
     */
    public void popResponse(Event event) {
        EventContext context = contexts.find(event);
        if (context == null || context.peekIncomingResponse() == null) {
            return;
        }
        IncomingResponse response = context.popIncomingResponse();
        contexts.releaseIfEmpty(event);
        response.close();
    }

    /**
     * Closes pending requests and responses, then stops all websites.
     */
    public void closeAll() {
        for (EventContext context : contexts.snapshot()) {
            context.drainOutgoingRequests().forEach(OutgoingRequest::close);
            context.drainIncomingResponses().forEach(IncomingResponse::close);
        }
        List<WebServer> copy;
        synchronized (servers) {
            copy = new ArrayList<>(servers.values());
            servers.clear();
        }
        for (WebServer server : copy) {
            server.closeAll();
        }
        client.close();
    }

}
