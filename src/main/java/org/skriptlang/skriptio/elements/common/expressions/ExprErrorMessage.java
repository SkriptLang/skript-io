package org.skriptlang.skriptio.elements.common.expressions;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.expressions.base.SimplePropertyExpression;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxRegistry;

@Name("Message of Error")
@Description("""
    The text-message attached to an error (if one is present).
    Not all errors specify a message.
    """)
@Example("""
        try:
            broadcast the text content of the request's body
        catch {_error}:
            broadcast {_error}'s message
        """)
@Since("1.0.0")
public class ExprErrorMessage extends SimplePropertyExpression<Throwable, String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, infoBuilder(
                        ExprErrorMessage.class, String.class, "message", "error", false)
                .supplier(ExprErrorMessage::new)
                .build());
    }

    @Override
    protected @NotNull String getPropertyName() {
        return "message";
    }

    @Override
    public @Nullable String convert(Throwable throwable) {
        return throwable.getMessage();
    }

    @Override
    public @NotNull Class<? extends String> getReturnType() {
        return String.class;
    }

}
