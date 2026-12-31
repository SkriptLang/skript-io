package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.expressions.base.SimplePropertyExpression;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.utility.web.Request;

@Name("Source of Request")
@Description("""
    The address a request was made from, in IP format.
    If present, this will be a text, e.g. `"127.0.0.1"`.
    """)
@Example("""
    open a website:
        broadcast the request's source
    """)
@Since("1.0.0")
public class ExprSourceOfRequest extends SimplePropertyExpression<Request, String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, infoBuilder(
                        ExprSourceOfRequest.class, String.class, "source", "request", false)
                .supplier(ExprSourceOfRequest::new)
                .build());
    }

    @Override
    protected @NotNull String getPropertyName() {
        return "source";
    }

    @Override
    public @Nullable String convert(Request request) {
        return request.getSource();
    }

    @Override
    public @NotNull Class<? extends String> getReturnType() {
        return String.class;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

}
