package org.skriptlang.skriptio.elements.common.effects;

import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.Variable;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.format.FormatInfo;
import org.skriptlang.skriptio.utility.Resource;

import java.util.Map;

@Name("Change: Indexed Set")
@Description("""
A special edition of the set changer that can maintain the indices of source data.
Used for converting resources from encoded formats (e.g. json, yaml) to indexed list variables.
""")
@Example("set {_options::*} to yaml contents of file")
@Example("set {_json::*} to json contents of the response")
@Example("""
        open a web request to https://localhost:3000/mysite:
            await the response:
                set {_result::*} to the response's json content
        """)
@Since("1.0.0")
public class EffIndexedSet extends EffEncode {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffIndexedSet.class, EffIndexedSet::new,
                "set %~objects% to [the] %*classinfo% content[s] of %resource%",
                "set %~objects% to %resource%'[s] %*classinfo% content[s]"));
    }

    private Expression<Resource> sourceExpression;
    private Variable<?> target;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        sourceExpression = (Expression<Resource>) expressions[2 - matchedPattern];
        if (((Literal<ClassInfo<?>>) expressions[1 + matchedPattern]).getSingle() instanceof FormatInfo<?> info) {
            classInfo = info;
            if (!Map.class.isAssignableFrom(info.getFormat().getType())) {
                return false;
            }
        } else {
            return false;
        }
        if (expressions[0] instanceof Variable<?> variable){
            target = variable;
        } else {
            return false;
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        Object source = deserialize(sourceExpression.getSingle(event));
        if (source != null) {
            change(target, source, event);
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("set", target, "to the", classInfo.getCodeName(), "contents of", sourceExpression)
                .toString();
    }

}
