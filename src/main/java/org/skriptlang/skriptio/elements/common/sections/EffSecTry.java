package org.skriptlang.skriptio.elements.common.sections;

import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.parser.ParserInstance;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.elements.common.effects.EffThrow;

import java.io.IOError;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

@Name("Try")
@Description("""
    Attempts to run the code in the section. If any part of the code encounters a (recoverable) error,
    the section will exit immediately and any remaining code will not be run.
    
    This means that the script may continue in an unexpected state (i.e. some variables may be different from expected)
    and so the `try` section should be used with caution.
    > To properly recover the program, specify the error you expect using a catch section.
    
    Any kind of delay is prohibited within the try section.
    ```
    try:
        do something
        wait 1 second # NO!
        do something
    ```
    If a delay is needed, the try-section should be split into multiple blocks around the delay.
    ```
    try:
        do something
    wait 1 second # ok
    try:
        do something
    ```
    
    Note that some errors are considered unrecoverable and the trigger *must* terminate.
    These will not be suppressed by a `try` section.""")
@Example("""
    try:
        add "hello" to the file
    """)
@Example("""
    try:
        set {_text} to the text content of the response
    catch {_error}
    """)
@Example("""
    try to kill player
    catch the null pointer error in {_error}
    """)
@Since("1.0.0")
public class EffSecTry extends EffectSection {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(EffSecTry.class, EffSecTry::new,
                "try",
                "try to <.+>"));
    }

    private static final Method walkMethod;

    static {
        // Find the TriggerItem walk method
        try {
            walkMethod = TriggerItem.class.getDeclaredMethod("walk", Event.class);
            walkMethod.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new Error("This version of Skript is not compatible.", e);
            // if we don't have TriggerItem#walk we are in an irreparable situation
        }
    }

    protected Throwable thrown;
    protected Effect effect;

    private static TriggerItem walk0(TriggerItem item, Event event)
            throws InvocationTargetException, IllegalAccessException {
        return (TriggerItem) walkMethod.invoke(item, event);
    }

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result, @Nullable SectionNode sectionNode,
                        @Nullable List<TriggerItem> list) {
        if (matchedPattern == 1) {
            // Set up try inline effect
            if (hasSection()) {
                Skript.error("'try to' cannot be used as a section.");
                return false;
            }
            String effect = result.regexes.getFirst().group();
            this.effect = Effect.parse(effect, "Can't understand this effect: " + effect);
            if (this.effect == null) {
                Skript.error("Couldn't parse 'try to' effect '" + effect + "'");
                return false;
            }
        } else {
            // Set up try section
            // TODO - this is called even if you use it as a section, figure out why
            if (!hasSection()) {
                Skript.error("'try' can be used only as a section.");
                return false;
            }
            assert sectionNode != null;
            ParserInstance parser = getParser();
            Kleenean wasDelayed = parser.getHasDelayBefore(), isDelayed;
            parser.setHasDelayBefore(Kleenean.FALSE);
            loadOptionalCode(sectionNode);
            isDelayed = parser.getHasDelayBefore();
            if (!isDelayed.isFalse()) {
                Skript.error("'try' sections cannot contain delays or delayed effects.");
                return false;
            }
            parser.setHasDelayBefore(isDelayed.or(wasDelayed));
        }
        return true;
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        thrown = null;
        if (effect != null) {
            // Attempt inline try
            try {
                effect.run(event);
            } catch (Exception | IOError ex) {
                thrown = ex;
                EffSecCatch.lastThrownError.set(ex);
            }
            return getNext();
        } else {
            // Attempt try-section
            if (first == null) {
                return walk(event, false);
            }
            if (last != null) {
                last.setNext(null);
            }
            try {
                walkUnsafe(first, event);
            } catch (Exception | IOError ex) {
                thrown = ex;
                EffSecCatch.lastThrownError.set(ex);
            }
            return walk(event, false);
        }
    }

    void walkUnsafe(TriggerItem start, Event event)
        throws IllegalAccessException { // Skript loves to report the exception and continue
        // Walk through trigger tree
        assert start != null && event != null; // Obviously, we can't do that
        TriggerItem item = start;
        try {
            while (item != null) { // We have to duplicate `item = item.walk(event)`
                item = walk0(item, event);
            }
        } catch (InvocationTargetException ex) {
            EffThrow.throwUncheckedException(ex.getCause());
        }
    }

    @Override
    public @NotNull String toString(Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("try")
                .appendIf(effect != null, "to", effect)
                .toString();
    }

}
