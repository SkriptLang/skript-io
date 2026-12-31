package org.skriptlang.skriptio.utility.web;

import ch.njol.skript.lang.Trigger;
import com.sun.net.httpserver.HttpExchange;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;

import java.net.URI;

public record SimpleHandler(WebServer server, URI path, Trigger trigger, boolean delayed, WebsiteSettings settings) implements PostHandler {

    @Override
    public void handle(HttpExchange exchange) {
        try {
            SkriptIO.runtime().scheduler().runOnMainThread(() -> handleMainThread(exchange));
        } catch (Throwable throwable) {
            exchange.close();
            SkriptIO.error(throwable);
        }
    }

    private void handleMainThread(HttpExchange exchange) {
        VisitWebsiteEvent event = new VisitWebsiteEvent(server, exchange, path, settings.maxRequestBodySize());
        boolean completed = false;
        try {
            completed = trigger.execute(event);
        } catch (Throwable throwable) {
            SkriptIO.error(throwable);
        } finally {
            if (event.isCancelled()) {
                exchange.close();
            } else if (!completed || !delayed) {
                event.closeResponse();
            }
        }
    }

}
