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
import java.net.URI;
import java.nio.file.Files;

@Name("Delete File/Directory")
@Description("Deletes the folder or file at the given path.")
@Example("recursively delete folder ./test/")
@Example("delete folder ./test/")
@Example("delete the file at ./config.txt")
@Since("1.0.0")
public class EffDeleteFile extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffDeleteFile.class, EffDeleteFile::new,
                "[recursive:recursive[ly]] delete [the] folder [at] %path%",
                "[recursive:recursive[ly]] delete [the] directory [at] %path%",
                "delete [the] file [at] %path%"));
    }

    private boolean recursive, folder;
    private Expression<URI> pathExpression;

    public static void delete(File file, boolean folder, boolean recursive) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.toPath().toAbsolutePath().normalize().equals(SkriptIO.runtime().paths().root())) {
            SkriptIO.error("Refusing to delete the root directory.");
            return;
        }
        if (folder) {
            if (!file.isDirectory()) {
                return;
            }
            if (recursive) {
                emptyDirectory(file);
            }
        } else if (!file.isFile()) {
            return;
        }
        if (!file.delete()) {
            SkriptIO.error("File '" + file + "' was not deleted.");
        }
    }

    protected static void emptyDirectory(File file) {
        File[] files = file.listFiles();
        if (files == null) {
            return;
        }
        for (File child : files) {
            if (!Files.isSymbolicLink(child.toPath()) && child.isDirectory()) {
                emptyDirectory(child);
            }
            if (!child.delete()) {
                SkriptIO.error("Inner file '" + child + "' was not deleted.");
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        pathExpression = (Expression<URI>) expressions[0];
        recursive = result.hasTag("recursive");
        folder = matchedPattern < 2;
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event);
        if (uri == null) {
            return;
        }
        File file = SkriptIO.file(uri);
        delete(file, folder, recursive);
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .appendIf(recursive, "recursively")
                .append("delete", folder ? "folder" : "file", pathExpression)
                .toString();
    }

}
