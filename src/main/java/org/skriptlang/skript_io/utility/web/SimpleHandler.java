package org.skriptlang.skript_io.utility.web;

import ch.njol.skript.lang.Trigger;
import com.sun.net.httpserver.HttpExchange;
import org.bukkit.Bukkit;
import org.skriptlang.skript_io.SkriptIO;
import org.skriptlang.skript_io.event.VisitWebsiteEvent;

import java.net.URI;

public record SimpleHandler(WebServer server, URI path, Trigger trigger) implements PostHandler {

    @Override
    public void handle(HttpExchange exchange) {
        if (Bukkit.isPrimaryThread()) {
            handleMainThread(exchange);
            return;
        }
        Bukkit.getScheduler().runTask(SkriptIO.getInstance(), () -> handleMainThread(exchange));
    }

    private void handleMainThread(HttpExchange exchange) {
        try {
            VisitWebsiteEvent event = new VisitWebsiteEvent(server, exchange, path);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
            trigger.execute(event);
        } catch (Throwable throwable) {
            SkriptIO.error(throwable);
        } finally {
            exchange.close();
        }
    }

}
