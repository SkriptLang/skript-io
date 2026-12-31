package org.skriptlang.skriptio.elements.common.effects;

import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.variables.Variables;
import ch.njol.util.Kleenean;
import ch.njol.util.StringUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.format.Format;
import org.skriptlang.skriptio.format.FormatInfo;
import org.skriptlang.skriptio.utility.Resource;
import org.skriptlang.skriptio.utility.Writable;

import java.util.Map;

@Name("Change: Reverse Indexed Set")
@Description("""
A special edition of the set changer that can maintain the indices of target data.
Used for converting resources from list variables to encoded formats (e.g. json, yaml).
""")
@Example("set yaml contents of file to {_options::*}")
@Example("""
    set {_json::key} to "something"
    set {_json::array::*} to "a", "b" and "c"
    open a web request to https://localhost:3000/mysite:
        set the request's method to "POST"
        set the json content of request to {_json::*}
    """)
@Since("1.0.0")
public class EffReverseIndexedSet extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffReverseIndexedSet.class, EffReverseIndexedSet::new,
                "set [the] %*classinfo% content[s] of %resource% to %objects%",
                "set %resource%'[s] %*classinfo% content[s] to %objects%"));
    }

    private Expression<Resource> targetExpression;
    private Variable<?> source;
    private FormatInfo<?> classInfo;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        targetExpression = (Expression<Resource>) expressions[1 - matchedPattern];
        if (((Literal<ClassInfo<?>>) expressions[matchedPattern]).getSingle() instanceof FormatInfo<?> info) {
            classInfo = info;
            if (!Map.class.isAssignableFrom(info.getFormat().getType())) {
                return false;
            }
        } else {
            return false;
        }
        if (expressions[2] instanceof Variable<?> variable) {
            source = variable;
        } else {
            return false;
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        Format<?> format = classInfo.getFormat();
        String name = StringUtils.substring(source.getName().toString(event), 0, -1);
        Object variable = Variables.getVariable(name + "*", event, source.isLocal());
        if (!(variable instanceof Map<?, ?> map)) {
            return;
        }
        EffEncode.convertLists(map);
        for (Resource file : targetExpression.getArray(event)) {
            if (file instanceof Writable writable) {
                format.to(writable, map);
            }
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("set the", classInfo.getCodeName(), "contents of", targetExpression, "to", source)
                .toString();
    }

}
