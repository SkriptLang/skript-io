package org.skriptlang.skriptio.elements.web.sections;

import ch.njol.skript.Skript;
import ch.njol.skript.config.EntryNode;
import ch.njol.skript.config.Node;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.EffectSection;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.Trigger;
import ch.njol.skript.lang.TriggerItem;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.runtime.WebService;
import org.skriptlang.skriptio.utility.web.CloseWebsiteTrigger;
import org.skriptlang.skriptio.utility.web.PostHandler;
import org.skriptlang.skriptio.utility.web.SimpleHandler;
import org.skriptlang.skriptio.utility.web.WebServer;
import org.skriptlang.skriptio.utility.web.WebsiteSettings;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

@Name("Open Website")
@Description("""
    Opens a website at the provided path and port, defaulting to the root path `/` on port `80`.
    Whenever a request is received, the code inside the `on request` section will be run.
    
    Responses to a request should start by sending a status code (e.g. `200` = OK) and then any data.
    
    Website paths should end in a separator `/`, and will handle any requests to their directory.
    A website on the root path `/` will accept any unhandled requests.
    This means that a website for `/foo/` will see requests to `/foo/page.html`,
    `/foo/q?key=value&key=value`, etc.
    
    Multiple websites cannot be opened on the same address and port *and* path.
    Multiple websites can be opened on *different* paths with the same address and port,
    such as `/foo/` and `/bar/`.
    Multiple websites can be opened on *different* addresses with the same port.
    """)
@Example("""
    open a website for /homepage/ on "127.0.0.1" with port 12345:
        max data size: 5000
        on request:
            set the status code to 200
            set the text content of the response to "<h1>Hello!</h1>"
    """)
@Example("""
    open a website with port 8123:
        on request:
            if the source of request is not "127.0.0.1":
                set the status code to 403
            else:
                set the status code to 200
    """)
@Since("1.0.0")
public class SecOpenServer extends EffectSection {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(SecOpenServer.class, SecOpenServer::new,
                "open [a] web[ ]site [for %-path%] [on %-string%] [(on|with) port %-number%]",
                "open [a] web[ ]server [for %-path%] [on %-string%] [(on|with) port %-number%]",
                "open [a] http server [for %-path%] [on %-string%] [(on|with) port %-number%]"));
    }

    protected @Nullable Expression<URI> pathExpression;
    protected @Nullable Expression<String> hostExpression;
    protected @Nullable Expression<Number> portExpression;
    protected Trigger trigger;
    protected boolean delayed;
    protected WebsiteSettings settings = WebsiteSettings.defaults();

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
        if (!hasSection() || sectionNode == null) {
            Skript.error("A webserver requires a response section.");
            return false;
        }
        pathExpression = (Expression<URI>) expressions[0];
        hostExpression = (Expression<String>) expressions[1];
        portExpression = (Expression<Number>) expressions[2];
        if (portExpression != null
            && portExpression instanceof Literal<Number> literal
            && literal.getSingle() != null
            && !validatePort(literal.getSingle().intValue())) {
            Skript.error("Valid webserver ports are between 1 and 65535.");
            return false;
        }

        SectionNode requestNode = null;
        long maxDataSize = WebsiteSettings.DEFAULT_MAX_REQUEST_BODY;
        for (Node child : sectionNode) {
            String key = child.getKey();
            if (key == null) {
                continue;
            }
            String trimmedKey = key.trim();
            if (child instanceof SectionNode childSection) {
                if (!trimmedKey.equalsIgnoreCase("on request")) {
                    Skript.error("Unknown website section '" + trimmedKey + "'.");
                    return false;
                }
                if (requestNode != null) {
                    Skript.error("A website can only have one 'on request' section.");
                    return false;
                }
                requestNode = childSection;
            } else if (child instanceof EntryNode entry) {
                switch (trimmedKey.toLowerCase(Locale.ROOT)) {
                    case "max data size" -> {
                        try {
                            maxDataSize = Long.parseLong(entry.getValue().trim());
                        } catch (NumberFormatException ex) {
                            Skript.error("Website setting 'max data size' must be a whole number.");
                            return false;
                        }
                        if (maxDataSize <= 0) {
                            Skript.error("Website setting 'max data size' must be greater than zero.");
                            return false;
                        }
                    }
                    default -> {
                        Skript.error("Unknown website setting '" + trimmedKey + "'.");
                        return false;
                    }
                }
            }
        }
        if (requestNode == null) {
            Skript.error("A website requires an 'on request' section.");
            return false;
        }
        settings = new WebsiteSettings(maxDataSize);

        AtomicBoolean delayed = new AtomicBoolean();
        trigger = loadCode(requestNode, "website request", null, () ->
                delayed.set(!getParser().getHasDelayBefore().isFalse()), VisitWebsiteEvent.class);
        this.delayed = delayed.get();
        if (this.delayed) {
            trigger.setNext(new CloseWebsiteTrigger());
        }
        return true;
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        URI path = pathExpression == null ? null : pathExpression.getSingle(event);
        if (path == null) {
            path = SkriptIO.ROOT;
        }
        int port = WebServer.DEFAULT_PORT;
        if (portExpression != null) {
            Number number = portExpression.getSingle(event);
            if (number != null) {
                port = number.intValue();
            }
        }
        if (!validatePort(port)) {
            SkriptIO.error("Invalid webserver port provided, port must be between 1 and 65535.");
            return walk(event, false);
        }
        if (!validatePath(path)) {
            return walk(event, false);
        }
        String host = hostExpression == null ? null : hostExpression.getSingle(event);
        InetSocketAddress address = WebService.resolveAddress(host, port);
        if (address == null) {
            SkriptIO.error("Invalid webserver address provided: " + host);
            return walk(event, false);
        }
        WebServer server = SkriptIO.runtime().web().getOrCreateServer(address);
        server.registerHandler(path, createHandler(server, path));
        server.prepareIfNecessary();
        return walk(event, false);
    }

    protected PostHandler createHandler(WebServer server, URI path) {
        assert first != null;
        return new SimpleHandler(server, path, trigger, delayed, settings);
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("open a website")
                .appendIf(pathExpression != null, "for", pathExpression)
                .appendIf(hostExpression != null, "on", hostExpression)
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
