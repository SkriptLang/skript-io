package org.skriptlang.skriptio.elements.common.sections;

import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skript.registration.SyntaxInfo;
import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.effects.Delay;
import ch.njol.skript.lang.EffectSection;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.skript.lang.Trigger;
import ch.njol.skript.lang.TriggerItem;
import ch.njol.skript.lang.util.SectionUtils;
import ch.njol.skript.variables.Variables;
import ch.njol.util.Kleenean;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.event.IoThreadEvent;
import java.util.List;

@Name("Run on IO Thread")
@Description("""
    Runs the code inside the section on a virtual IO thread.
    
    If 'and wait' is used, the outer trigger pauses and resumes on the main thread once the section finishes.
    Without 'and wait', the outer trigger continues immediately and the section runs in an isolated local scope.
    Delays cannot be used inside this section. Outer event values are not available inside the section.
    """)
@Example("""
    on load:
        run on io thread and wait:
            set {_content} to the text content of file "./data.txt"
        broadcast {_content}
    """)
@Since("1.0.0")
public class SecRunOnIoThread extends EffectSection {

    private boolean wait;
    private Trigger trigger;

    @Override
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean isDelayed,
                        SkriptParser.@NotNull ParseResult result, @Nullable SectionNode sectionNode,
                        @Nullable List<TriggerItem> triggerItems) {
        if (!hasSection() || sectionNode == null) {
            Skript.error("A 'run on io thread' section requires a section to run.");
            return false;
        }
        wait = matchedPattern == 1;
        trigger = SectionUtils.loadLinkedCode("run on io thread", (beforeLoading, afterLoading) ->
                loadCode(sectionNode, "run on io thread", beforeLoading, afterLoading)
        );
        if (wait && trigger != null) {
            getParser().setHasDelayBefore(Kleenean.TRUE);
        }
        return trigger != null;
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        if (trigger == null) {
            return walk(event, false);
        }
        if (!wait) {
            IoThreadEvent ioEvent = new IoThreadEvent();
            Variables.setLocalVariables(ioEvent, Variables.copyLocalVariables(event));
            SkriptIO.submitIoTask(() -> {
                try {
                    TriggerItem.walk(trigger, ioEvent);
                } catch (Throwable throwable) {
                    SkriptIO.error(throwable);
                } finally {
                    Variables.removeLocals(ioEvent);
                }
            });
            return walk(event, false);
        }

        IoThreadEvent localsHolder = new IoThreadEvent();
        Variables.setLocalVariables(localsHolder, Variables.removeLocals(event));
        TriggerItem next = walk(event, false);
        SkriptIO.submitIoTask(() -> {
            IoThreadEvent ioEvent = new IoThreadEvent();
            Throwable failure = null;
            try {
                Variables.withLocalVariables(localsHolder, ioEvent, () -> TriggerItem.walk(trigger, ioEvent));
            } catch (Throwable throwable) {
                failure = throwable;
            } finally {
                Variables.removeLocals(ioEvent);
            }
            Object resultLocals = Variables.removeLocals(localsHolder);
            Throwable capturedFailure = failure;
            Bukkit.getScheduler().runTask(SkriptIO.getInstance(), () -> {
                Delay.addDelayedEvent(event);
                if (resultLocals != null) {
                    Variables.setLocalVariables(event, resultLocals);
                }
                try {
                    if (capturedFailure != null) {
                        SkriptIO.throwSafe(capturedFailure);
                    }
                    TriggerItem.walk(next, event);
                } finally {
                    Variables.removeLocals(event);
                }
            });
        });
        return null;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "run on io thread" + (wait ? " and wait" : "");
    }

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(SecRunOnIoThread.class, SecRunOnIoThread::new,
                "run on [the] io thread",
                "run on [the] io thread and wait"));
    }

}
