package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.Skript;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.util.SimpleExpression;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;

@Name("Query Parameter of Request")
@Description("The decoded value of a query parameter from the current incoming request.")
@Example("""
    open a website with port 8080:
        on request:
            set {_page} to query parameter "page" of request
            if {_page} is set:
                broadcast "page: %{_page}%"
    """)
@Since("1.0.0")
public class ExprQueryParameterOfRequest extends SimpleExpression<String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprQueryParameterOfRequest.class, String.class)
                .supplier(ExprQueryParameterOfRequest::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns(
                        "[the] query param[eter] %string% of [the] [incoming] request",
                        "[the] [incoming] request'[s] query param[eter] %string%")
                .build());
    }

    private Expression<String> nameExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        @NotNull ParseResult result) {
        if (!getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
            Skript.error("Query parameters can only be used inside a website handler.");
            return false;
        }
        nameExpression = (Expression<String>) expressions[0];
        return true;
    }

    @Override
    protected String @NotNull [] get(@NotNull Event event) {
        if (!(event instanceof VisitWebsiteEvent visit)) {
            return new String[0];
        }
        String name = nameExpression.getSingle(event);
        if (name == null) {
            return new String[0];
        }
        String value = visit.getRequest().getQueryParameter(name);
        return value == null ? new String[0] : new String[] {value};
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<? extends String> getReturnType() {
        return String.class;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "query parameter " + nameExpression.toString(event, debug) + " of request";
    }

}
