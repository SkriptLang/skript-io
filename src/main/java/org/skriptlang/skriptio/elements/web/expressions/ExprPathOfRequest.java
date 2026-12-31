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

import java.net.URI;

@Name("Path of Request")
@Description("""
    The (file) path a web request is asking for.
    This is typically a browser asking for a page, e.g. `/something/page.html`.
    
    Properly-formatted requests typically start with an absolute `/...`.
    
    > Be careful when serving content based on a request!
    > If you do not filter requests (e.g. prohibiting `../`) then the requester may be able to
    access system files outside the server directory.
    """)
@Example("""
    open a website:
        broadcast the request's path
    """)
@Since("1.0.0")
public class ExprPathOfRequest extends SimplePropertyExpression<Request, URI> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, infoBuilder(
                        ExprPathOfRequest.class, URI.class, "path", "request", false)
                .supplier(ExprPathOfRequest::new)
                .build());
    }

    @Override
    protected @NotNull String getPropertyName() {
        return "path";
    }

    @Override
    public @Nullable URI convert(Request request) {
        return request.getPath();
    }

    @Override
    public @NotNull Class<? extends URI> getReturnType() {
        return URI.class;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

}
