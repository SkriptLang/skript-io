package org.skriptlang.skriptio.utility.web;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.Writable;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;

/**
 * A prepared outgoing HTTP request.
 * The request is sent when a response is expected.
 */
public final class OutgoingRequest implements Writable, MutableRequest, Closeable {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);

    private final URI uri;
    private final ByteArrayOutputStream body = new ByteArrayOutputStream();
    private final Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private String method = "GET";
    private boolean complete;

    public OutgoingRequest(URI uri) {
        this.uri = uri;
    }

    @Override
    public URI getPath() {
        return uri;
    }

    @Override
    public String getSource() {
        return Bukkit.getIp();
    }

    @Override
    public String getMethod() {
        return method;
    }

    @Override
    public void setMethod(String method) {
        if (complete) {
            SkriptIO.error("Cannot change the method of a completed request.");
            return;
        }
        if (method == null || method.isBlank()) {
            return;
        }
        this.method = method;
    }

    @Override
    public String getContentType() {
        return getHeader("Content-Type");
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
        return headers.get(header);
    }

    @Override
    public void setHeader(String header, String value) {
        if (complete) {
            SkriptIO.error("Cannot change headers of a completed request.");
            return;
        }
        if (header == null || header.isBlank()) {
            return;
        }
        headers.put(header, String.valueOf(value));
    }

    @Override
    public void removeHeader(String header) {
        if (complete) {
            SkriptIO.error("Cannot change headers of a completed request.");
            return;
        }
        if (header == null || header.isBlank()) {
            return;
        }
        headers.remove(header);
    }

    @Override
    public @NotNull OutputStream acquireWriter() throws IOException {
        if (complete) {
            throw new IOException("Request has already been sent.");
        }
        return body;
    }

    @Override
    public void clear() {
        if (complete) {
            SkriptIO.error("Cannot clear the body of a completed request.");
            return;
        }
        body.reset();
    }

    /**
     * Sends the request and returns the response.
     */
    public synchronized IncomingResponse send(HttpClient client) throws IOException, InterruptedException {
        if (complete) {
            throw new IOException("Request has already been sent.");
        }
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                    .timeout(REQUEST_TIMEOUT);
            HttpRequest.BodyPublisher publisher = body.size() == 0
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofByteArray(body.toByteArray());
            builder.method(method, publisher);
            headers.forEach(builder::header);
            HttpResponse<InputStream> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
            complete = true;
            return new IncomingResponse(response);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid HTTP request: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void close() {
        complete = true;
    }

}
