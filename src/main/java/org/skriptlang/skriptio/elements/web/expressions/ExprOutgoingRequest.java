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
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.elements.web.sections.SecOpenRequest;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

@Name("Outgoing Request")
@Description("""
    The current request being made to a website.""")
@Example("""
    open a request to http://my-api-here:
        set the request's json content to {_data::*}
    """)
@Since("1.0.0")
public class ExprOutgoingRequest extends SimpleExpression<OutgoingRequest> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprOutgoingRequest.class, OutgoingRequest.class)
                .supplier(ExprOutgoingRequest::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns("[the] [outgoing] request")
                .build());
    }

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        SkriptParser.@NotNull ParseResult result) {
        return getParser().isCurrentSection(SecOpenRequest.class);
    }

    @Override
    protected OutgoingRequest @NotNull [] get(@NotNull Event event) {
        OutgoingRequest request = SkriptIO.runtime().web().currentRequest(event);
        if (request != null) {
            return new OutgoingRequest[] {request};
        }
        return new OutgoingRequest[0];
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
    public @NotNull Class<OutgoingRequest> getReturnType() {
        return OutgoingRequest.class;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "the outgoing request";
    }

}
