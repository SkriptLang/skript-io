package org.skriptlang.skriptio.elements.common.effects;

import ch.njol.skript.Skript;
import ch.njol.skript.classes.Changer;
import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.Variable;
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
import org.skriptlang.skriptio.utility.Readable;
import org.skriptlang.skriptio.utility.Resource;
import org.skriptlang.skriptio.utility.Writable;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Name("Encode")
@Description("""
    Used for converting data from one format to another.
    The `encode %source% as %format% (in|[in]to) %target%` pattern converts string text into
    the format, and stores the result in the target variable.
    The `decode %source% from %format% (in|[in]to) %target%` pattern converts an encoded variable into
    text, and stores the result in the target.
    
    Some data formats encode from one text to another (e.g. text -> url-encoded text, text -> gzip).
    These formats require a regular variable as their encoding target/decoding source.
    
    Other data formats support special text <-> list variable mapping, (e.g. json objects, yaml trees).
    These formats require a **list** variable as their encoding target/decoding source.
    """)
@Example("""
        set {_raw text} to "{""key"": ""value""}"
        encode {_raw text} as json to {_json::*}
        # _json::key = "value"
        """)
@Example("""
        set {_json::key} to "value"
        set {_json::number} to 5.5
        decode {_json::*} from json to {_raw text}
        # {"key": "value", "number": 5.5}
        """)
@Example("encode \"hello there\" as gzip to {_compressed}")
@Example("decode {_compressed} from gzip to {_raw text}")
@Example("decode {_config::*} from yaml to {_raw text}")
@Since("1.0.0")
public class EffEncode extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffEncode.class, EffEncode::new,
                "encode %object% as %*classinfo% (in|[in]to) %~objects%",
                "decode %~objects% from %*classinfo% (in|[in]to) %object%"));
    }

    private static final String SEPARATOR = Variable.SEPARATOR;

    protected FormatInfo<?> classInfo;
    private Expression<Object> sourceExpression;
    private Expression<Object> targetExpression;
    private Variable<?> targetVariable;
    private boolean isEncoding, isMap;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result) {
        if (((Literal<ClassInfo<?>>) expressions[1]).getSingle() instanceof FormatInfo<?> info) {
            classInfo = info;
        } else {
            Skript.error("The encoding must be a registered format.");
            return false;
        }
        sourceExpression = (Expression<Object>) expressions[0];
        targetExpression = (Expression<Object>) expressions[2];
        isEncoding = matchedPattern == 0;
        isMap = Map.class.isAssignableFrom(info.getFormat().getType());
        if (isEncoding) {
            if (!(targetExpression instanceof Variable<Object> variable) || (isMap && !variable.isList())) {
                Skript.error("The encoding target must be a " + (isMap ? "list " : "") + "variable.");
                return false;
            }
            targetVariable = variable;
        } else if (isMap || (!sourceExpression.isSingle() && !(sourceExpression instanceof Variable<?>))) {
            if (!(sourceExpression instanceof Variable<Object> variable) || !variable.isList()) {
                Skript.error("The decoding source must be a " + (isMap ? "list " : "") + "variable.");
                return false;
            }
            targetVariable = variable;
        }
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        Format<?> format = classInfo.getFormat();
        if (isEncoding) {
            encode(event, format);
        } else {
            decode(event, format);
        }
    }

    private void encode(Event event, Format<?> format) {
        Object source = sourceExpression.getSingle(event);
        if (isMap) {
            Object converted = source instanceof Resource resource
                    ? deserialize(resource)
                    : source == null ? null : deserializeText(format, String.valueOf(source));
            if (converted != null) {
                change(targetVariable, converted, event);
            }
            return;
        }
        String value = toText(source);
        if (value == null) {
            return;
        }
        change(targetVariable, Writable.format(format, value), event);
    }

    private void decode(Event event, Format<?> format) {
        if (isMap) {
            Object source = null;
            String name = StringUtils.substring(targetVariable.getName().toString(event), 0, -1);
            source = Variables.getVariable(name + "*", event, targetVariable.isLocal());
            if (!(source instanceof Map<?, ?> map)) {
                return;
            }
            convertLists(map);
            Object target = targetExpression.getSingle(event);
            if (target instanceof Writable writable) {
                format.to(writable, map);
            } else {
                targetExpression.change(event, new Object[] {Writable.format(format, map)}, Changer.ChangeMode.SET);
            }
            return;
        }
        Object source = sourceExpression.getSingle(event);
        String decoded;
        if (source instanceof Readable readable) {
            decoded = readFormatted(format, readable);
        } else if (source != null) {
            decoded = deserializeText(format, String.valueOf(source)) instanceof String string ? string : null;
        } else {
            return;
        }
        if (decoded == null) {
            return;
        }
        Object target = targetExpression.getSingle(event);
        if (target instanceof Writable writable) {
            writable.write(decoded);
        } else {
            targetExpression.change(event, new Object[] {decoded}, Changer.ChangeMode.SET);
        }
    }

    private static @Nullable String toText(@Nullable Object source) {
        if (source instanceof Readable readable) {
            return readable.readAll();
        }
        return source == null ? null : String.valueOf(source);
    }

    private static @Nullable String readFormatted(Format<?> format, Readable readable) {
        Object value = format.from(readable);
        return value instanceof String string ? string : null;
    }

    protected @Nullable Object deserialize(Resource resource) {
        if (!(resource instanceof Readable readable)) {
            return null;
        }
        return classInfo.getFormat().from(readable);
    }

    protected @Nullable Object deserializeText(Format<?> format, String source) {
        Readable readable = Readable.simple(new ByteArrayInputStream(source.getBytes(format.charset())));
        return format.from(readable);
    }

    protected void change(Variable<?> target, Object source, Event event) {
        if (!(source instanceof Map<?, ?> map) || !target.isList()) {
            Object[] array;
            if (source instanceof Object[] objects) {
                array = objects;
            } else {
                array = new Object[] {source};
            }
            target.change(event, array, Changer.ChangeMode.SET);
        } else {
            set(event, target, map);
        }
    }

    protected void set(Event event, Variable<?> variable, Map<?, ?> map) {
        set(event, variable, (Object) null);
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            Object value = entry.getValue();
            set(event, variable, key, value);
        }
    }

    protected void set(Event event, Variable<?> variable, String key, Object value) {
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key2 = String.valueOf(entry.getKey());
                Object value2 = entry.getValue();
                set(event, variable, key + SEPARATOR + key2, value2);
            }
        }
        else if (value instanceof List<?> list) {
            int index = 0;
            for (Object object : list) {
                set(event, variable, key + SEPARATOR + ++index, object);
            }
        } else {
            setIndex(event, variable, key, value);
        }
    }

    private void set(Event event, Variable<?> target, Object value) {
        Variables.setVariable(target.getName().toString(event), value, event, target.isLocal());
    }

    private void setIndex(Event event, Variable<?> target, String index, @Nullable Object value) {
        String name = target.getName().toString(event);
        Variables.setVariable(name.substring(0, name.length() - 1) + index, value, event, target.isLocal());
    }

    @SuppressWarnings({"unchecked", "RawUseOfParameterized"})
    public static void convertLists(Map<?, ?> map) {
        for (Map.Entry entry : map.entrySet()) {
            Object value = entry.getValue();
            if (!(value instanceof Map<?, ?> child)) {
                continue;
            }
            if (couldBeList(child)) {
                entry.setValue(convertToList(child));
            } else {
                convertLists(child);
            }
        }
    }

    private static List<?> convertToList(Map<?, ?> map) {
        HashMap<Integer, Object> sorter = new HashMap<>(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            int number = Integer.parseInt(key);
            sorter.put(number, entry.getValue());
        }
        return new ArrayList<>(sorter.values());
    }

    private static boolean couldBeList(Map<?, ?> map) {
        for (Object object : map.keySet()) {
            if (object == null) {
                return false;
            }
            String string = String.valueOf(object);
            for (char c : string.toCharArray()) {
                if (c < '0' || c > '9') {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        if (isEncoding) {
            return new SyntaxStringBuilder(event, debug)
                    .append("encode", sourceExpression, "as", classInfo, "into", targetExpression)
                    .toString();
        }
        return new SyntaxStringBuilder(event, debug)
                .append("decode", sourceExpression, "from", classInfo, "into", targetExpression)
                .toString();
    }

}
