package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.Skript;
import ch.njol.skript.classes.Changer.ChangeMode;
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
import org.skriptlang.skriptio.elements.web.effects.EffAcceptResponse;
import org.skriptlang.skriptio.elements.web.sections.SecOpenRequest;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.IncomingResponse;

@Name("Incoming Response")
@Description("""
    A response to a request you made to a website.
    This resource can be read from (in order to receive data).
    """)
@Example("""
     open a web request to https://skriptlang.org:
        set the request's method to "GET"
        await the response:
            broadcast the response's text content
     """)
@Since("1.0.0")
public class ExprIncomingResponse extends SimpleExpression<IncomingResponse> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprIncomingResponse.class, IncomingResponse.class)
                .supplier(ExprIncomingResponse::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns("[the] [incoming] response")
                .build());
    }

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        @NotNull ParseResult result) {
        if (!getParser().isCurrentSection(SecOpenRequest.class)) {
            Skript.error("This expression can only be used inside a request section");
            return false;
        }
        return true;
    }

    @Override
    protected IncomingResponse @NotNull [] get(@NotNull Event event) {
        if (SkriptIO.runtime().web().currentResponse(event) instanceof IncomingResponse readable) {
            return new IncomingResponse[] {readable};
        }
        return new IncomingResponse[0];
    }

    @Override
    public Class<?> [] acceptChange(@NotNull ChangeMode mode) {
        return null;
    }

    @Override
    public @NotNull Class<IncomingResponse> getReturnType() {
        return IncomingResponse.class;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "the incoming response";
    }

}
