package org.skriptlang.skriptio.elements.file.expressions;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.util.SimpleExpression;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.path.ResourcePath;

import java.net.URI;
import java.nio.file.Path;

@Name("File in Directory")
@Description("Returns a file relative to a directory.")
@Example("""
        set {_folder} to ./test/
        set {_file} to ./MyFile.txt in directory {_folder}
        """)
@Since("1.0.0")
public class ExprFileInDirectory extends SimpleExpression<URI> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprFileInDirectory.class, URI.class)
                .supplier(ExprFileInDirectory::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns("[[the] file] %path% in [(directory|folder)] %path%")
                .build());
    }

    private Expression<URI> targetExpression, sourceExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?>[] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        @NotNull ParseResult result) {
        sourceExpression = (Expression<URI>) expressions[0];
        targetExpression = (Expression<URI>) expressions[1];
        return true;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<? extends URI> getReturnType() {
        return URI.class;
    }

    @Override
    protected URI @NotNull [] get(@NotNull Event event) {
        URI target = targetExpression.getSingle(event), source = sourceExpression.getSingle(event);
        if (target == null || source == null) {
            return new URI[0];
        }
        ResourcePath directory = ResourcePath.of(target);
        ResourcePath file = ResourcePath.of(source);
        if (directory == null || file == null) {
            return new URI[0];
        }
        ResourcePath joined = directory.join(file);
        if (joined == null) {
            return new URI[0];
        }
        Path resolved = SkriptIO.runtime().paths().resolveLocal(joined);
        if (resolved == null) {
            return new URI[0];
        }
        return new URI[] {resolved.toUri()};
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("file", sourceExpression, "in directory", targetExpression)
                .toString();
    }

}
