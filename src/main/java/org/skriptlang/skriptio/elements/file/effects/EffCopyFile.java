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
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;

@Name("Copy File/Directory")
@Description("""
    Copies a file or folder to a target position, replacing files at the destination.
    If the 'into' version is used, the source will be copied inside the target directory.
    """)
@Example("copy file ./example/test.txt to ./config/test.txt")
@Example("copy file ./test.txt into ./config/")
@Example("copy folder ./example/ to ./config/")
@Since("1.0.0")
public class EffCopyFile extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffCopyFile.class, EffCopyFile::new,
                "copy [the] file [at] %path% [into:in]to %path%",
                "copy [the] (folder|directory) [at] %path% [into:in]to %path%"));
    }

    private boolean folder;
    private boolean into;
    private Expression<URI> pathExpression;
    private Expression<URI> targetExpression;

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
        URI uri = pathExpression.getSingle(event);
        URI result = targetExpression.getSingle(event);
        if (uri == null || result == null) {
            return;
        }
        File file = SkriptIO.file(uri);
        File target = SkriptIO.file(result);
        if (file == null || target == null || !file.exists()) {
            return;
        }
        if (file.toPath().toAbsolutePath().normalize().equals(SkriptIO.runtime().paths().root())) {
            SkriptIO.error("Refusing to copy the root directory.");
            return;
        }
        if (folder && !file.isDirectory()) {
            return;
        }
        if (!folder && !file.isFile()) {
            return;
        }
        try {
            Path from = file.toPath();
            Path to;
            if (into) {
                if (!target.isDirectory()) {
                    SkriptIO.error("Tried to copy into non-directory '" + target + "'");
                    return;
                }
                to = target.toPath().resolve(from.getFileName());
            } else if (target.isDirectory()) {
                to = target.toPath().resolve(from.getFileName());
            } else {
                to = target.toPath();
            }
            if (folder) {
                copyDirectory(from, to);
            } else {
                copyFile(from, to);
            }
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    private static void copyFile(Path from, Path to) throws IOException {
        if (to.getParent() != null) {
            Files.createDirectories(to.getParent());
        }
        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void copyDirectory(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(dir)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(file)) {
                    return FileVisitResult.CONTINUE;
                }
                Path target = to.resolve(from.relativize(file).toString());
                if (target.getParent() != null) {
                    Files.createDirectories(target.getParent());
                }
                Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append(folder ? "copy folder" : "copy file", pathExpression, into ? "into" : "to", targetExpression)
                .toString();
    }

}
