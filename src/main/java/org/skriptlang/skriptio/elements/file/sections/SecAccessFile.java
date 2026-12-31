package org.skriptlang.skriptio.elements.file.sections;

import ch.njol.skript.config.SectionNode;
import ch.njol.skript.effects.Delay;
import ch.njol.skript.lang.EffectSection;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.TriggerItem;
import ch.njol.skript.variables.Variables;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.CloseTrigger;
import org.skriptlang.skriptio.utility.file.FileController;

import java.io.IOException;
import java.net.URI;
import java.util.List;

public abstract class SecAccessFile extends EffectSection {

    protected Expression<URI> pathExpression;
    protected boolean async;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result, @Nullable SectionNode sectionNode,
                        @Nullable List<TriggerItem> list) {
        pathExpression = (Expression<URI>) expressions[0];
        if (hasSection()) {
            assert sectionNode != null;
            Kleenean isDelayed;
            getParser().setHasDelayBefore(Kleenean.FALSE);
            loadOptionalCode(sectionNode);
            isDelayed = getParser().getHasDelayBefore();
            async = !isDelayed.isFalse();
            getParser().setHasDelayBefore(Kleenean.TRUE);
        }
        return true;
    }

    protected @Nullable TriggerItem walk(FileController controller, Event event) {
        if (first == null) {
            close(controller);
            return walk(event, false);
        }
        if (async) {
            if (last == null) {
                close(controller);
                return walk(event, false);
            }
            SkriptIO.runtime().files().push(event, controller);
            Delay.addDelayedEvent(event);
            Object variables = Variables.removeLocals(event);
            TriggerItem next = walk(event, false);
            if (variables != null) {
                Variables.setLocalVariables(event, variables);
            }
            last.setNext(new CloseTrigger(controller, next) {
                @Override
                protected boolean run(Event e) {
                    SkriptIO.runtime().files().pop(event);
                    return super.run(e);
                }
            });
            TriggerItem.walk(first, event);
            return null;
        } else {
            if (last != null) {
                last.setNext(null);
            }
            SkriptIO.runtime().files().push(event, controller);
            try {
                TriggerItem.walk(first, event);
            } catch (Exception ex) {
                SkriptIO.error(ex);
            } finally {
                SkriptIO.runtime().files().pop(event);
                close(controller);
            }
        }
        return walk(event, false);
    }

    private void close(FileController controller) {
        try {
            controller.close();
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "access file " + pathExpression.toString(event, debug);
    }

}
