package org.skriptlang.skriptio.runtime;

import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.IncomingResponse;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;
import org.skriptlang.skriptio.utility.web.WebServer;

import java.io.IOException;
import java.net.InetSocketAddress;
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
    private final Map<InetSocketAddress, WebServer> servers = new HashMap<>();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    WebService(EventContexts contexts) {
        this.contexts = contexts;
    }

    /**
     * Resolves a bind address, returning null if the host cannot be resolved.
     */
    public static @Nullable InetSocketAddress resolveAddress(@Nullable String host, int port) {
        if (host == null || host.isBlank()) {
            return new InetSocketAddress(port);
        }
        InetSocketAddress address = new InetSocketAddress(host.trim(), port);
        return address.isUnresolved() ? null : address;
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
     * Returns the server bound to the address, or null.
     */
    public @Nullable WebServer getServer(InetSocketAddress address) {
        synchronized (servers) {
            return servers.get(address);
        }
    }

    /**
     * Returns the servers listening on the port.
     */
    public List<WebServer> getServers(int port) {
        synchronized (servers) {
            List<WebServer> matches = new ArrayList<>();
            for (Map.Entry<InetSocketAddress, WebServer> entry : servers.entrySet()) {
                if (entry.getKey().getPort() == port) {
                    matches.add(entry.getValue());
                }
            }
            return matches;
        }
    }

    /**
     * Returns the server for the address, creating one if needed.
     */
    public WebServer getOrCreateServer(InetSocketAddress address) {
        synchronized (servers) {
            return servers.computeIfAbsent(address, WebServer::new);
        }
    }

    /**
     * Stops and removes the server bound to the address.
     */
    public void closeServer(InetSocketAddress address) {
        WebServer server;
        synchronized (servers) {
            server = servers.remove(address);
        }
        if (server != null) {
            server.closeAll();
        }
    }

    /**
     * Stops and removes every server listening on the port.
     */
    public void closeServers(int port) {
        List<WebServer> removed = new ArrayList<>();
        synchronized (servers) {
            servers.entrySet().removeIf(entry -> {
                if (entry.getKey().getPort() == port) {
                    removed.add(entry.getValue());
                    return true;
                }
                return false;
            });
        }
        for (WebServer server : removed) {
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
