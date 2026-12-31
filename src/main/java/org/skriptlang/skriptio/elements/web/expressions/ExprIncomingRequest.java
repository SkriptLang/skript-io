package org.skriptlang.skriptio.elements.web.expressions;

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
import org.skriptlang.skriptio.utility.web.IncomingRequest;

@Name("Incoming Request")
@Description("""
    The current request being made of your website.
    This is typically a browser asking for a page.
    """)
@Example("""
    open a website:
        set {_file} to path of request
        if file {_file} exists:
            set the status code to 200
            transfer {_file} to the response
            # Be careful!
            # This example doesn't restrict access to any files
        else:
            set the status code to 404
            add "Page not found." to the response
    """)
@Since("1.0.0")
public class ExprIncomingRequest extends SimpleExpression<IncomingRequest> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprIncomingRequest.class, IncomingRequest.class)
                .supplier(ExprIncomingRequest::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns("[the] [incoming] request")
                .build());
    }

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        SkriptParser.@NotNull ParseResult result) {
        return getParser().isCurrentEvent(VisitWebsiteEvent.class);
    }

    @Override
    protected IncomingRequest @NotNull [] get(@NotNull Event event) {
        if (event instanceof VisitWebsiteEvent visit) {
            return new IncomingRequest[] {new IncomingRequest(visit.getExchange())};
        }
        return new IncomingRequest[0];
    }

    @Override
    public Class<?> [] acceptChange(Changer.@NotNull ChangeMode mode) {
        return null;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<IncomingRequest> getReturnType() {
        return IncomingRequest.class;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "the incoming request";
    }

}
