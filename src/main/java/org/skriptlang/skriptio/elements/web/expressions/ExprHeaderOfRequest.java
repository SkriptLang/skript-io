package org.skriptlang.skriptio.elements.web.expressions;

import ch.njol.skript.classes.Changer;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.expressions.base.PropertyExpression;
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
import org.skriptlang.skriptio.utility.web.MutableTransaction;
import org.skriptlang.skriptio.utility.web.Transaction;

@Name("Header of Request")
@Description("""
    A key/value-based header in a request, such as "Content-Type" -> "text/html".
    
    Request headers information about the client requesting the resource.
    Response headers hold information about the response.
    """)
@Example("""
    open a web request to http://localhost:3000:
        set the request's "Content-Encoding" header to "gzip"
    """)
@Since("1.0.0")
public class ExprHeaderOfRequest extends SimpleExpression<String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprHeaderOfRequest.class, String.class)
                .supplier(ExprHeaderOfRequest::new)
                .priority(PropertyExpression.DEFAULT_PRIORITY)
                .addPatterns(
                        "[the] %string% header of %transaction%",
                        "%transaction%'[s] %string% header")
                .build());
    }

    private Expression<Transaction> requestExpression;
    private Expression<String> headerExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?>[] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        ParseResult result) {
        requestExpression = ((Expression<Transaction>) expressions[1 - matchedPattern]);
        headerExpression = ((Expression<String>) expressions[matchedPattern]);
        return true;
    }

    @Override
    protected @Nullable String[] get(Event event) {
        Transaction request = requestExpression.getSingle(event);
        if (request == null) {
            return new String[0];
        }
        return new String[] {request.getHeader(headerExpression.getSingle(event))};
    }

    @Override
    @Nullable
    public Class<?>[] acceptChange(Changer.@NotNull ChangeMode mode) {
        return switch (mode) {
            case SET -> CollectionUtils.array(String.class);
            case DELETE, RESET -> CollectionUtils.array();
            default -> null;
        };
    }

    @Override
    public void change(@NotNull Event event, Object @Nullable [] delta, Changer.@NotNull ChangeMode mode) {
        Transaction request = requestExpression.getSingle(event);
        if (request == null) {
            return;
        }
        String header = headerExpression.getSingle(event);
        if (header == null || header.isBlank()) {
            return;
        }
        if (!(request instanceof MutableTransaction mutable)) {
            SkriptIO.error("Cannot change the headers of a read-only transaction.");
            return;
        }
        if (mode == Changer.ChangeMode.DELETE || mode == Changer.ChangeMode.RESET) {
            mutable.removeHeader(header);
            return;
        }
        if (delta == null || delta.length < 1) {
            return;
        }
        mutable.setHeader(header, String.valueOf(delta[0]));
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
        return new SyntaxStringBuilder(event, debug)
                .append("the", headerExpression, "of", requestExpression)
                .toString();
    }

}
