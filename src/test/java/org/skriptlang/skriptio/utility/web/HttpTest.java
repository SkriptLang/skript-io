package org.skriptlang.skriptio.utility.web;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class HttpTest {

    @Test
    public void outgoingRequestSendsAndReadsResponse() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> header = new AtomicReference<>();
        AtomicReference<String> removedHeader = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/echo", exchange -> {
            method.set(exchange.getRequestMethod());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            header.set(exchange.getRequestHeaders().getFirst("X-Test"));
            removedHeader.set(exchange.getRequestHeaders().getFirst("X-Remove"));
            byte[] response = ("echo:" + body.get()).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain");
            exchange.getResponseHeaders().set("X-Response", "ok");
            exchange.sendResponseHeaders(201, response.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            OutgoingRequest request = new OutgoingRequest(URI.create("http://127.0.0.1:" + port + "/echo"));
            request.setMethod("POST");
            request.setContentType("text/plain");
            request.setHeader("X-Test", "abc");
            request.setHeader("X-Remove", "gone");
            request.removeHeader("X-Remove");
            request.write("hello");

            try (IncomingResponse response = request.send(HttpClient.newHttpClient())) {
                assertEquals(201, response.statusCode());
                assertEquals("POST", response.getMethod());
                assertEquals("text/plain", response.getContentType());
                assertEquals("ok", response.getHeader("X-Response"));
                assertEquals("echo:hello", response.readAll());
            }

            assertEquals("POST", method.get());
            assertEquals("hello", body.get());
            assertEquals("abc", header.get());
            assertNull(removedHeader.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void webServerHandlesRequestAndResponse() throws Exception {
        WebServer server = new WebServer(new InetSocketAddress("127.0.0.1", 0));
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> header = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> query = new AtomicReference<>();

        server.registerHandler(URI.create("/echo/"), exchange -> {
            IncomingRequest request = new IncomingRequest(exchange, 1024);
            method.set(request.getMethod());
            path.set(request.getPath().toString());
            header.set(request.getHeader("X-Request"));
            contentType.set(request.getContentType());
            query.set(request.getQueryParameter("q"));
            String body = request.readAll();

            VisitWebsiteEvent event = new VisitWebsiteEvent(server, exchange, URI.create("/echo/"));
            OutgoingResponse response = new OutgoingResponse(event, exchange);
            response.setStatusCode(201);
            response.setHeader("X-Response", "ok");
            response.write("echo:" + body);
            event.closeResponse();
        });
        server.prepare();
        try {
            assertNotNull(server.boundAddress());
            int port = server.boundAddress().getPort();
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create("http://127.0.0.1:" + port + "/echo/test?q=1"))
                    .header("X-Request", "abc")
                    .header("Content-Type", "text/plain")
                    .POST(HttpRequest.BodyPublishers.ofString("hello"))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(201, response.statusCode());
            assertEquals("ok", response.headers().firstValue("X-Response").orElse(null));
            assertEquals("echo:hello", response.body());
            assertEquals("POST", method.get());
            assertEquals("/echo/test", path.get());
            assertEquals("abc", header.get());
            assertEquals("text/plain", contentType.get());
            assertEquals("1", query.get());
        } finally {
            server.closeAll();
        }
        assertNull(server.boundAddress());
    }

    @Test
    public void webServerClosesHandlers() throws Exception {
        WebServer server = new WebServer(new InetSocketAddress("127.0.0.1", 0));
        URI path = URI.create("/");
        AtomicInteger requests = new AtomicInteger();
        server.registerHandler(path, exchange -> {
            requests.incrementAndGet();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.prepare();
        try {
            int port = server.boundAddress().getPort();
            HttpClient client = HttpClient.newHttpClient();
            URI uri = URI.create("http://127.0.0.1:" + port + "/");

            assertEquals(204, client.send(HttpRequest.newBuilder(uri).GET().build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(1, requests.get());

            server.closeHandler(path);

            assertEquals(404, client.send(HttpRequest.newBuilder(uri).GET().build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(1, requests.get());
        } finally {
            server.closeAll();
        }
    }

    @Test
    public void limitedInputStopsReadingPastLimit() {
        InputStream stream = new LimitedInputStream(
                new ByteArrayInputStream("abcdef".getBytes(StandardCharsets.UTF_8)), 3);
        assertThrows(IOException.class, stream::readAllBytes);
    }

}
