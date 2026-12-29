package org.skriptlang.skript_io.utility;

import ch.njol.skript.lang.TriggerItem;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript_io.SkriptIO;

import java.io.Closeable;

public class CloseTrigger extends TriggerItem {

    private final Closeable closeable;
    private final @Nullable TriggerItem next;

    public CloseTrigger(Closeable closeable, @Nullable TriggerItem next) {
        this.closeable = closeable;
        this.next = next;
    }

    @Override
    protected @Nullable TriggerItem walk(Event event) {
        run(event);
        return next;
    }

    @Override
    protected boolean run(Event event) {
        try {
            closeable.close();
        } catch (Exception ex) {
            SkriptIO.error(ex);
        }
        return true;
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "close resource";
    }

}
