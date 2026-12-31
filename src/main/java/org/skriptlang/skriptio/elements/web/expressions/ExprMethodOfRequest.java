package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.classes.Changer;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.expressions.base.SimplePropertyExpression;
import ch.njol.util.coll.CollectionUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.MutableRequest;
import org.skriptlang.skriptio.utility.web.Transaction;

@Name("Method of Request")
@Description("""
    The type of a web request, such as "GET" or "POST" or "PATCH".
    
    Requests for data (e.g. asking for a webpage) typically use "GET".
    Sending data (e.g. submitting a form, searching) typically uses "POST".
    """)
@Example("""
    open a website:
        if method of request is "GET":
            # ...
    """)
@Since("1.0.0")
public class ExprMethodOfRequest extends SimplePropertyExpression<Transaction, String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, infoBuilder(
                        ExprMethodOfRequest.class, String.class, "method", "transaction", false)
                .supplier(ExprMethodOfRequest::new)
                .build());
    }

    @Override
    protected @NotNull String getPropertyName() {
        return "method";
    }

    @Override
    public @Nullable String convert(Transaction request) {
        return request.getMethod();
    }

    @Override
    @Nullable
    public Class<?>[] acceptChange(Changer.@NotNull ChangeMode mode) {
        return mode == Changer.ChangeMode.SET
                ? CollectionUtils.array(String.class)
                : null;
    }

    @Override
    public void change(@NotNull Event event, Object @Nullable [] delta, Changer.@NotNull ChangeMode mode) {
        if (delta == null) {
            return;
        }
        String method = (String) delta[0];
        if (method == null) {
            return;
        }
        Transaction request = getExpr().getSingle(event);
        if (request == null) {
            return;
        }
        if (request instanceof MutableRequest mutable) {
            mutable.setMethod(method);
        } else {
            SkriptIO.error("Cannot change the method of a read-only request.");
        }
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
