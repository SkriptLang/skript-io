package org.skriptlang.skriptio.elements.file.expressions;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.expressions.base.SimplePropertyExpression;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.util.Kleenean;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.file.FileController;

import java.net.URI;

@Name("Size of Path")
@Description("The size (in bytes) of a file by path. Non-files have a size of zero.")
@Example("set {_size} to the size of ./test.txt")
@Since("1.0.0")
public class ExprSizeOfPath extends SimplePropertyExpression<URI, Number> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, infoBuilder(
                        ExprSizeOfPath.class, Number.class, "[file] size", "path", false)
                .supplier(ExprSizeOfPath::new)
                .build());
    }

    @Override
    public boolean init(Expression<?>[] exprs, int matchedPattern, Kleenean isDelayed,
                        SkriptParser.ParseResult parseResult) {
        return super.init(exprs, matchedPattern, isDelayed, parseResult);
    }

    @Override
    protected @NotNull String getPropertyName() {
        return "size";
    }

    @Override
    public @Nullable Number convert(URI uri) {
        return FileController.sizeOf(SkriptIO.fileNoError(uri));
    }

    @Override
    public @NotNull Class<? extends Number> getReturnType() {
        return Long.class;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

}
