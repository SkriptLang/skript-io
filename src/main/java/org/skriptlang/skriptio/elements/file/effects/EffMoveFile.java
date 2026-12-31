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

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Name("Move File/Directory")
@Description("""
    Moves a file or folder to a target position, overwriting the previous file.
    The source file or folder will replace whatever is at the destination path.
    If the 'into' version is used, the source will be moved inside the target directory, rather than replacing it.
    """)
@Example("move file ./example/test.txt to ./config/test.txt")
@Example("move file ./test.txt to ./blob.txt")
@Example("move file ./test.txt into ./config/")
@Example("move folder ./example/ to ./config/")
@Example("move folder ./example/ into ./config/")
@Since("1.0.0")
public class EffMoveFile extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffMoveFile.class, EffMoveFile::new,
                "move [the] file [at] %path% [into:in]to %path%",
                "move [the] (folder|directory) [at] %path% [into:in]to %path%"));
    }

    private boolean folder;
    private boolean into;
    private Expression<URI> pathExpression, targetExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        pathExpression = (Expression<URI>) expressions[0];
        targetExpression = (Expression<URI>) expressions[1];
        folder = matchedPattern > 0;
        into = result.hasTag("into");
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event), result = targetExpression.getSingle(event);
        if (uri == null || result == null) {
            return;
        }
        File file = SkriptIO.file(uri);
        File target = SkriptIO.file(result);
        if (file == null || target == null || !file.exists()) {
            return;
        }
        if (file.toPath().toAbsolutePath().normalize().equals(SkriptIO.runtime().paths().root())) {
            SkriptIO.error("Refusing to move the root directory.");
            return;
        }
        try {
            Path from = file.toPath(), to;
            if (into && !target.isDirectory()) {
                SkriptIO.error("Tried to move file '" + file + "' into non-directory '" + target + "'");
                return;
            } else if (into) {
                to = target.toPath().resolve(from.getFileName());
            } else if (file.isFile() && target.isFile()) {
                to = target.toPath();
            } else if (file.isFile() && target.isDirectory()) {
                to = target.toPath().resolve(from.getFileName());
            } else {
                to = target.toPath();
            }
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append(folder ? "move folder" : "move file", pathExpression, into ? "into" : "to", targetExpression)
                .toString();
    }

}
