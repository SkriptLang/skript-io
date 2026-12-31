package org.skriptlang.skriptio.utility.web;

import com.sun.net.httpserver.HttpServer;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WebServer {

    public static final int DEFAULT_PORT = 80,
        DEFAULT_BACKLOG = 0;
    public static final long MAX_REQUEST_BODY = 64_000_000L;

    protected final InetSocketAddress address;
    private final Map<URI, PostHandler> handlers;
    private ExecutorService executor;
    private HttpServer server;

    public WebServer(int port) {
        this(new InetSocketAddress(port));
    }

    public WebServer(InetSocketAddress address) {
        this.address = address;
        handlers = new HashMap<>();
    }

    public int port() {
        return address.getPort();
    }

    public @Nullable InetSocketAddress boundAddress() {
        return server == null ? null : server.getAddress();
    }

    public void prepareIfNecessary() {
        if (server == null) {
            prepare();
        }
    }

    public void registerHandler(URI uri, PostHandler handler) {
        if (handlers.containsKey(uri) && server != null) {
            server.removeContext(uri.toString());
        }
        handlers.put(uri, handler);
        if (server == null) {
            return;
        }
        server.createContext(uri.toString(), handler);
    }

    public void closeHandler(URI uri) {
        if (!handlers.containsKey(uri)) {
            return;
        }
        handlers.remove(uri);
        if (server == null) {
            return;
        }
        server.removeContext(uri.toString());
    }

    public void prepare() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        executor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("skript-io-http-", 0).factory());
        try {
            HttpServer newServer = HttpServer.create(address, DEFAULT_BACKLOG);
            for (Map.Entry<URI, PostHandler> entry : handlers.entrySet()) {
                newServer.createContext(entry.getKey().toString(), entry.getValue());
            }
            newServer.setExecutor(executor);
            newServer.start();
            server = newServer;
        } catch (IOException ex) {
            executor.shutdownNow();
            executor = null;
            SkriptIO.error(ex);
        }
    }

    public void closeAll() {
        if (server != null) {
            server.stop(1);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        handlers.clear();
    }

}
