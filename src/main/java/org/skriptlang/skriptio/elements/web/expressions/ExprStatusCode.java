package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.Skript;
import ch.njol.skript.classes.Changer;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.util.SimpleExpression;
import ch.njol.util.Kleenean;
import ch.njol.util.coll.CollectionUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;
import org.skriptlang.skriptio.utility.web.MutableResponse;
import org.skriptlang.skriptio.utility.web.Response;
import org.skriptlang.skriptio.utility.web.Transaction;

@Name("Status Code")
@Description("""
    The status code of a web request.
    A `200` status is OK.
    
    When receiving a response, this is the status of your previous request.
    
    When responding to a request, this must be set before data can be transferred.
    """)
@Example("""
    open a website:
        set the status code to 200 # OK
        transfer ./site/index.html to the response
    """)
@Since("1.0.0")
public class ExprStatusCode extends SimpleExpression<Number> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprStatusCode.class, Number.class)
                .supplier(ExprStatusCode::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns(
                        "[the] status code",
                        "([the] status code of %-response%|%-response%'[s] status code)")
                .build());
    }

    private @Nullable Expression<Transaction> response;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        @NotNull ParseResult result) {
        if (getParser().isCurrentEvent(VisitWebsiteEvent.class)) {
            return true;
        }
        if (matchedPattern == 0) {
            Skript.error("You can't use '" + result.expr + "' outside a website section.");
            return false;
        } else {
            response = (Expression<Transaction>) expressions[0];
            return true;
        }
    }

    @Override
    protected Number @NotNull [] get(@NotNull Event event) {
        if (response != null && response.getSingle(event) instanceof Response res) {
            return new Number[] {res.statusCode()};
        } else if (event instanceof VisitWebsiteEvent visit) {
            return new Number[] {visit.getStatusCode()};
        } else if (SkriptIO.runtime().web().currentResponse(event) instanceof Response res) {
            return new Number[] {res.statusCode()};
        } else {
            return new Number[0];
        }
    }

    @Override
    public Class<?>[] acceptChange(Changer.@NotNull ChangeMode mode) {
        if (mode == Changer.ChangeMode.SET) {
            return CollectionUtils.array(Number.class, Integer.class, Long.class);
        }
        return null;
    }

    @Override
    public void change(@NotNull Event event, Object @Nullable [] delta, Changer.@NotNull ChangeMode mode) {
        if (response != null && response.getSingle(event) instanceof Response res) {
            if (mode == Changer.ChangeMode.SET) {
                if (delta == null || delta.length < 1) {
                    return;
                }
                if (delta[0] instanceof Number number) {
                    if (res instanceof MutableResponse mutable) {
                        mutable.setStatusCode(number.intValue());
                    } else {
                        SkriptIO.error("Cannot change the status code of a read-only response.");
                    }
                }
            }
        } else if (event instanceof VisitWebsiteEvent visit) {
            if (mode == Changer.ChangeMode.SET) {
                if (delta == null || delta.length < 1) {
                    return;
                }
                if (delta[0] instanceof Number number) {
                    visit.setStatusCode(number.intValue());
                }
            }
        }
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<Number> getReturnType() {
        return Number.class;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("the status code")
                .appendIf(response != null, "of", response)
                .toString();
    }

}
