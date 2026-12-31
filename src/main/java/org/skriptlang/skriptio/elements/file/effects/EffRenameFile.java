package org.skriptlang.skriptio.elements.file.effects;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.path.ResourcePath;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

@Name("Rename File")
@Description("Renames a file or directory. To rename a directory please use the 'move' effect.")
@Example("rename file ./example/test.txt to \"blob.txt\"")
@Since("1.0.0")
public class EffRenameFile extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffRenameFile.class, EffRenameFile::new,
                "rename [the] file [at] %path% to %string%",
                "rename %*path% to %string%"));
    }

    private Expression<URI> pathExpression;
    private Expression<String> stringExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        pathExpression = (Expression<URI>) expressions[0];
        stringExpression = (Expression<String>) expressions[1];
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event);
        String name = stringExpression.getSingle(event);
        if (uri == null || name == null || name.isBlank()
                || name.indexOf('/') >= 0 || name.indexOf(File.separatorChar) >= 0
                || name.equals(".") || name.equals("..")) {
            return;
        }
        File file = SkriptIO.file(uri);
        if (file == null || file.isDirectory()) {
            return;
        }
        Path target = SkriptIO.runtime().paths().resolveLocal(ResourcePath.of(file.toPath().resolveSibling(name)));
        if (target == null) {
            SkriptIO.error("Rename target is not allowed: " + name);
            return;
        }
        try {
            Files.move(file.toPath(), target);
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("rename file", pathExpression, "to", stringExpression)
                .toString();
    }

}
