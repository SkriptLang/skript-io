package org.skriptlang.skriptio.elements.file.sections;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.TriggerItem;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.file.FileController;

import java.io.File;
import java.net.URI;

import static org.skriptlang.skriptio.utility.file.FileController.READ;
import static org.skriptlang.skriptio.utility.file.FileController.WRITE;

@Name("Edit File")
@Description("""
    Opens a file at a path for reading and writing.
    If the file does not exist or is inaccessible, the section will not be run.
    """)
@Example("""
    edit file ./test.txt:
        set the text contents of the file to "line 1"
        add "line 2" to the lines of the file
    """)
@Since("1.0.0")
public class SecEditFile extends SecAccessFile {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(SecEditFile.class, SecEditFile::new,
                "(edit|open) [(a|the)] file [at] %path%"));
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event);
        if (uri == null) {
            return walk(event, false);
        }
        File file = SkriptIO.file(uri);
        if (file == null) {
            return walk(event, false);
        }
        return edit(file, event);
    }

    protected @Nullable TriggerItem edit(File file, Event event) {
        if (!file.exists() || !file.isFile()) {
            return walk(event, false);
        }
        assert first != null;
        FileController controller = SkriptIO.runtime().files().open(file, READ | WRITE);
        return walk(controller, event);
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "edit file " + pathExpression.toString(event, debug);
    }

}
