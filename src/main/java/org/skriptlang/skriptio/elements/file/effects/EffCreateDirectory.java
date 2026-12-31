package org.skriptlang.skriptio.elements.file.effects;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;

import java.io.File;
import java.net.URI;

@Name("Create Directory")
@Description("Creates a new folder at the given path, if one does not exist.")
@Example("create a new folder ./test/")
@Since("1.0.0")
public class EffCreateDirectory extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffCreateDirectory.class, EffCreateDirectory::new,
                "(create|make) [a] [new] folder [at] %path%",
                "(create|make) [a] [new] directory [at] %path%"));
    }

    private Expression<URI> pathExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        pathExpression = (Expression<URI>) expressions[0];
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event);
        if (uri == null) {
            return;
        }
        File file = SkriptIO.file(uri);
        if (file == null) {
            return;
        }
        if (file.exists() || file.isFile()) {
            return;
        }
        if (!file.mkdirs() && !file.isDirectory()) {
            SkriptIO.error("Directory '" + file + "' could not be created.");
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "create directory " + pathExpression.toString(event, debug);
    }

}
