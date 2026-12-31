package org.skriptlang.skriptio.elements.web.effects;

import ch.njol.skript.Skript;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.runtime.WebService;
import org.skriptlang.skriptio.utility.web.WebServer;

import java.net.InetSocketAddress;
import java.net.URI;

@Name("Close Website")
@Description("""
    Closes the website at a given path, address, and/or port, or the current website.
    The website will stop accepting connections.
    
    Any currently-open tasks may continue to run in the background.
    
    After closing a website, its path will become available for reuse.
    After closing all websites running on a port, it may take a little time before the
    operating system frees the port for reuse.
    """)
@Example("""
    open a website for /landing/:
        on request:
            transfer ./site/welcome.html to the response
            close the current website
    """)
@Since("1.0.0")
public class EffCloseServer extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffCloseServer.class, EffCloseServer::new,
                "close [the] current web[ ](site|server)",
                "close [the] (web[ ]|http )server [at %-path%] [on %-string%] [(on|with) port %-number%]",
                "close [the] web[ ]site [at %-path%] [on %-string%] [(on|with) port %-number%]"));
    }

    protected @Nullable Expression<URI> pathExpression;
    protected @Nullable Expression<String> hostExpression;
    protected @Nullable Expression<Number> portExpression;
    protected boolean current;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        if (matchedPattern == 0) {
            if (!getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
                Skript.error("You can't use '" + result.expr + "' outside a website section.");
                return false;
            }
            current = true;
        } else {
            pathExpression = (Expression<URI>) expressions[0];
            hostExpression = (Expression<String>) expressions[1];
            portExpression = (Expression<Number>) expressions[2];
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        if (current) {
            if (event instanceof VisitWebsiteEvent visit) {
                visit.getServer().closeHandler(visit.getHandlerRoot());
            }
            return;
        }

        URI uri = pathExpression == null ? null : pathExpression.getSingle(event);
        boolean hasPath = uri != null;
        String host = hostExpression == null ? null : hostExpression.getSingle(event);
        boolean hasHost = host != null && !host.isBlank();

        int targetPort = WebServer.DEFAULT_PORT;
        if (portExpression != null) {
            Number number = portExpression.getSingle(event);
            if (number != null) {
                targetPort = number.intValue();
            }
        }

        WebService web = SkriptIO.runtime().web();
        if (hasHost) {
            InetSocketAddress address = WebService.resolveAddress(host, targetPort);
            if (address == null) {
                SkriptIO.error("Invalid webserver address provided: " + host);
                return;
            }
            if (hasPath) {
                WebServer server = web.getServer(address);
                if (server != null) {
                    server.closeHandler(uri);
                }
            } else {
                web.closeServer(address);
            }
            return;
        }

        if (hasPath) {
            for (WebServer server : web.getServers(targetPort)) {
                server.closeHandler(uri);
            }
        } else {
            web.closeServers(targetPort);
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        if (current) {
            return "close the current website";
        }
        return new SyntaxStringBuilder(event, debug)
                .append("close the website")
                .appendIf(pathExpression != null, "at", pathExpression)
                .appendIf(hostExpression != null, "on", hostExpression)
                .appendIf(portExpression != null, "with port", portExpression)
                .toString();
    }

}
