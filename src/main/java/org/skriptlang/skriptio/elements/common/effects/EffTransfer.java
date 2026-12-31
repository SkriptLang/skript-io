package org.skriptlang.skriptio.elements.common.effects;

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
import org.skriptlang.skriptio.utility.Readable;
import org.skriptlang.skriptio.utility.ResourceTransfer;
import org.skriptlang.skriptio.utility.Writable;

import java.io.File;
import java.net.URI;

@Name("Transfer")
@Description("""
    Safely copies data from one (readable) resource to another (writable) resource.
    Useful for responding to a web request with a file (or copying one file into another).
    
    For moving files between folders, see the move file effect.
    """)
@Example("transfer {input} to {output}")
@Example("""
        open a website for /site/ with port 3000:
            transfer ./test.html to the response
        """)
@Since("1.0.0")
public class EffTransfer extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffTransfer.class, EffTransfer::new,
                "transfer %readable% [in]to %writable%",
                "transfer %path% [in]to %writable%"));
    }

    private boolean path;
    private Expression<Readable> sourceExpression;
    private Expression<Writable> targetExpression;
    private Expression<URI> pathExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        if (matchedPattern == 0) {
            sourceExpression = (Expression<Readable>) expressions[0];
        } else {
            pathExpression = (Expression<URI>) expressions[0];
        }
        targetExpression = (Expression<Writable>) expressions[1];
        path = matchedPattern == 1;
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        Writable target = targetExpression.getSingle(event);
        if (target == null) {
            return;
        }
        if (path) {
            File file = SkriptIO.file(pathExpression.getSingle(event));
            ResourceTransfer.transfer(file, target);
            return;
        }
        Readable source = sourceExpression.getSingle(event);
        if (source == null) {
            return;
        }
        ResourceTransfer.transfer(source, target);
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        Object part = path ? pathExpression : sourceExpression;
        return new SyntaxStringBuilder(event, debug)
                .append("transfer", part, "to", targetExpression)
                .toString();
    }

}
