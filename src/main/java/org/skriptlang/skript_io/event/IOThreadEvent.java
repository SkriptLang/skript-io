package org.skriptlang.skript_io.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Synthetic event used to execute detached local scopes on an IO thread.
 */
public final class IoThreadEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    public IoThreadEvent() {
        super(true);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

}
