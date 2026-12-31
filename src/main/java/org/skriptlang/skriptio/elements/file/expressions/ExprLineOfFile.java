package org.skriptlang.skriptio.elements.file.expressions;

import ch.njol.skript.Skript;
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
import org.skriptlang.skriptio.elements.file.sections.SecAccessFile;
import org.skriptlang.skriptio.utility.file.FileController;

@Name("Line of File")
@Description("Reads an individual line of a file. Line indexing begins at 1. The value will be empty if the file " +
    "ended or could not be read.")
@Example("broadcast line 1 of the current file")
@Since("1.0.0")
public class ExprLineOfFile extends SimpleExpression<String> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EXPRESSION, SyntaxInfo.Expression.builder(ExprLineOfFile.class, String.class)
                .supplier(ExprLineOfFile::new)
                .priority(SyntaxInfo.SIMPLE)
                .addPatterns("line %number% of [the] [current] file")
                .build());
    }

    private Expression<Number> lineExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?>[] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        @NotNull ParseResult result) {
        if (!getParser().isCurrentSection(SecAccessFile.class)) {
            Skript.error("You can't use '" + result.expr + "' outside a file access section.");
            return false;
        }
        lineExpression = (Expression<Number>) expressions[0];
        return true;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public @NotNull Class<? extends String> getReturnType() {
        return String.class;
    }

    @Override
    protected String @NotNull [] get(@NotNull Event event) {
        Number lineNumber = lineExpression.getSingle(event);
        int line = lineNumber != null
                ? Math.max(0, (lineNumber.intValue() - 1))
                : 0;
        FileController file = SkriptIO.runtime().files().current(event);
        if (file == null) {
            return new String[0];
        }
        String text = file.getLine(line);
        return new String[] {text};
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("line", lineExpression, "of the current file")
                .toString();
    }

}
