package org.skriptlang.skriptio.elements.common.effects;

import ch.njol.skript.Skript;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.format.ErrorInfo;

@Name("Throw Error")
@Description("""
Produces an error that terminates the current trigger, unless it is 'caught' by a try/catch section.

This error will terminate each section in turn, propagating up the program,
until it reaches a 'breakpoint' (a delay, a function call, an event trigger) or a try/catch section.
No code after this error will be run, unless it was previously scheduled in the trigger.
""")
@Example("throw an error with message \"oops!\"")
@Example("throw an io error with message \"file broke :(\"")
@Example("throw a null pointer error")
@Since("1.0.0")
public class EffThrow extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffThrow.class, EffThrow::new,
                "throw a[n] %*classinfo%",
                "throw a[n] %*classinfo% with message %string%"));
    }

    private boolean hasMessage;
    private ErrorInfo<?> errorType;
    private Expression<String> message;

    public static void throwUncheckedException(Throwable exception) {
        SkriptIO.throwSafe(exception);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        hasMessage = matchedPattern == 1;
        if (expressions[0] instanceof Literal<?> literal && literal.getSingle() instanceof ErrorInfo<?> info) {
            errorType = info;
        } else {
            Skript.error("Only error types may be thrown.");
            return false;
        }
        if (hasMessage) {
            message = (Expression<String>) expressions[1];
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        Throwable throwable;
        if (hasMessage) {
            throwable = errorType.create(message.getSingle(event));
        } else {
            throwable = errorType.create(null);
        }
        throwException(throwable);
    }

    private void throwException(Throwable exception) {
        EffThrow.throwUncheckedException(exception);
    }

    @Override
    public @NotNull String toString(Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("throw an", errorType)
                .appendIf(hasMessage, "with message", message)
                .toString();
    }

}
