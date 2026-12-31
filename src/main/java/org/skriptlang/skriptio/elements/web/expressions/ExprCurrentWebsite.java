package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.Skript;
import ch.njol.skript.classes.Changer;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.skript.lang.util.SimpleExpression;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.utility.web.WebServer;

@Name("Current Website")
@Description("The current website, in a website section.")
@Example("""
    open a website:
        close the current website
    """)
@Since("1.0.0")
public class ExprCurrentWebsite extends SimpleExpression<WebServer> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprCurrentWebsite.class, WebServer.class)
                .supplier(ExprCurrentWebsite::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns(
                        "[the] [current] web[ ]site",
                        "[the] [current] web[ ]server",
                        "[the] [current] http server")
                .build());
    }

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        SkriptParser.@NotNull ParseResult result) {
        if (!getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
            Skript.error("You can't use '" + result.expr + "' outside a website section.");
            return false;
        }
        return true;
    }

    @Override
    protected WebServer @NotNull [] get(@NotNull Event event) {
        if (event instanceof VisitWebsiteEvent visit) {
            return new WebServer[] {visit.getServer()};
        }
        return new WebServer[0];
    }

    @Override
    public Class<?>[] acceptChange(Changer.@NotNull ChangeMode mode) {
        return null;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<WebServer> getReturnType() {
        return WebServer.class;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "the website";
    }

}
