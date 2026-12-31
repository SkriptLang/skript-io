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
import org.skriptlang.skriptio.utility.web.WebServer;

import java.net.URI;

@Name("Close Website")
@Description("""
    Closes the website at a given path and/or port, or the current website.
    The website will stop accepting connections.
    
    Any currently-open tasks may continue to run in the background.
    
    After closing a website, its path will become available for reuse.
    After closing all websites running on a port, it may take a little time before the
    operating system frees the port for reuse.
    """)
@Example("""
    open a website for /landing/:
        transfer ./site/welcome.html to the response
        close the current website
    """)
@Since("1.0.0")
public class EffCloseServer extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffCloseServer.class, EffCloseServer::new,
                "close [the] (web[ ]|http )server [at %-path%] [(on|with) port %-number%]",
                "close [the] web[ ]site [at %-path%] [(on|with) port %-number%]",
                "close [the] [current] web[ ](site|server)"));
    }

    protected @Nullable Expression<URI> pathExpression;
    protected @Nullable Expression<Number> portExpression;
    protected boolean current;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        if (matchedPattern == 2) {
            if (!getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
                Skript.error("You can't use '" + result.expr + "' outside a website section.");
                return false;
            }
            current = true;
        } else {
            pathExpression = (Expression<URI>) expressions[0];
            portExpression = (Expression<Number>) expressions[1];
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        if (current && event instanceof VisitWebsiteEvent visit) {
            visit.getServer().closeHandler(visit.getHandlerRoot());
        }
        boolean hasPath, hasPort;
        URI uri = null;
        int port = 0;

        path:
        if (pathExpression != null) {
            uri = pathExpression.getSingle(event);
            if (uri == null) {
                hasPath = false;
                break path;
            }
            hasPath = true;
        } else {
            hasPath = false;
        }

        port:
        if (portExpression != null) {
            Number number = portExpression.getSingle(event);
            if (number == null) {
                hasPort = false;
                break port;
            }
            hasPort = true;
            port = number.intValue();
        } else {
            hasPort = false;
        }

        int targetPort = hasPort ? port : WebServer.DEFAULT_PORT;
        WebServer server = SkriptIO.runtime().web().getServer(targetPort);

        if (server == null) {
            return;
        }

        if (hasPath) {
            server.closeHandler(uri);
        } else {
            SkriptIO.runtime().web().closeServer(targetPort);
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
                .appendIf(portExpression != null, "with port", portExpression)
                .toString();
    }

}
