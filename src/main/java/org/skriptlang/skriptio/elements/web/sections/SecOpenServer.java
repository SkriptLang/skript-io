package org.skriptlang.skriptio.elements.web.sections;

import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.utility.web.CloseWebsiteTrigger;
import org.skriptlang.skriptio.utility.web.PostHandler;
import org.skriptlang.skriptio.utility.web.SimpleHandler;
import org.skriptlang.skriptio.utility.web.WebServer;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Name("Open Website")
@Description("""
    Opens a website at the provided path and port, defaulting to the root path `/` on port `80`.
    Whenever a request is received, the code inside the section will be run.
    
    Responses to a request should start by sending a status code (e.g. `200` = OK) and then any data.
    
    Website paths should end in a separator `/`, and will handle any requests to their directory.
    A website on the root path `/` will accept any unhandled requests.
    This means that a website for `/foo/` will see requests to `/foo/page.html`,
    `/foo/q?key=value&key=value`, etc.
    
    Multiple websites cannot be opened on the same port *and* path.
    Multiple websites can be opened on *different* paths with the same port,
    such as `/foo/` and `/bar/`.
    Multiple websites can be opened on *different* ports with the same path,
    such as `localhost:321/foo/` and `localhost:123/foo/`.
    """)
@Example("""
    open a website for /homepage/ on port 12345:
        # http://localhost:12345/homepage
        set the status code to 200
        add "<body>" to the response
        add "<h1>Hello!</h1>" to the response
        add "<p>There are %size of all players% players online.</p>" to the response
        add "</body>" to the response
    """)
@Example("""
    open a website on port 8123:
        # http://localhost:8123
        if the source of request is not "127.0.0.1":
            set the status code to 403 # forbidden
        else:
            set the status code to 200 # ok
    """)
@Since("1.0.0")
public class SecOpenServer extends EffectSection {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(SecOpenServer.class, SecOpenServer::new,
                "open ([a] web[ ]|[an] http )server [for %-path%] [(on|with) port %-number%]",
                "open [a] web[ ]site [for %-path%] [(on|with) port %-number%]"));
    }

    protected @Nullable Expression<URI> pathExpression;

    protected @Nullable Expression<Number> portExpression;
    protected Trigger trigger;
    protected boolean delayed;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result, @Nullable SectionNode sectionNode,
                        @Nullable List<TriggerItem> list) {
        if (getParser().isCurrentSection(SecOpenServer.class)
            || getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
            Skript.error("You can't open a webserver inside a webserver response.");
            return false;
        }
        if (!hasSection()) {
            Skript.error("A webserver requires a response section.");
            return false;
        }
        pathExpression = (Expression<URI>) expressions[0];
        portExpression = (Expression<Number>) expressions[1];
        if (portExpression != null
            && portExpression instanceof Literal<Number> literal
            && !validatePort(literal.getSingle().intValue())) {
            Skript.error("Valid webserver ports are between 1 and 65535.");
            return false;
        }
        assert sectionNode != null;
        AtomicBoolean delayed = new AtomicBoolean();
        trigger = loadCode(sectionNode, "website visit event", null, () ->
                delayed.set(!getParser().getHasDelayBefore().isFalse()), VisitWebsiteEvent.class);
        this.delayed = delayed.get();
        if (this.delayed) {
            trigger.setNext(new CloseWebsiteTrigger());
        }
        return true;
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        URI path;
        int port;
        if (pathExpression != null) {
            path = pathExpression.getSingle(event);
        } else {
            path = SkriptIO.ROOT;
        }
        if (path == null) {
            return walk(event, false);
        }
        if (portExpression != null) {
            Number number = portExpression.getSingle(event);
            if (number == null) {
                port = WebServer.DEFAULT_PORT;
            } else {
                port = number.intValue();
            }
        } else {
            port = WebServer.DEFAULT_PORT;
        }
        if (!validatePort(port)) {
            SkriptIO.error("Invalid webserver port provided, port must be between 1 and 65535.");
            return walk(event, false);
        }
        if (!validatePath(path)) {
            return walk(event, false);
        }
        WebServer server = SkriptIO.runtime().web().getOrCreateServer(port);
        server.registerHandler(path, createHandler(server, path));
        server.prepareIfNecessary();
        return walk(event, false);
    }

    protected PostHandler createHandler(WebServer server, URI path) {
        assert first != null;
        return new SimpleHandler(server, path, trigger, delayed);
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("open a website")
                .appendIf(pathExpression != null, "for", pathExpression)
                .appendIf(portExpression != null, "with port", portExpression)
                .toString();
    }

    private boolean validatePath(URI path) {
        if (path == null) {
            return false;
        }
        String string = path.toString();
        if (string.equals("/")) {
            return true;
        }
        if (string.isEmpty() || string.isBlank()) {
            SkriptIO.error("Webserver path must not be blank.");
            return false;
        }
        if (!string.startsWith("/")) {
            SkriptIO.error("Webserver path `" + string + " ` should start with a slash `/` character.");
            return false;
        }
        if (!string.endsWith("/")) {
            SkriptIO.error("Webserver path `" + string + " ` should end with a slash `/` character.");
            return false;
        }
        if (string.contains(" ")) {
            SkriptIO.error("Webserver path `" + string + " ` must not contain whitespace.");
            return false;
        }
        return true;
    }

    private boolean validatePort(int port) {
        return port > 0 && port < 65536;
    }

}
