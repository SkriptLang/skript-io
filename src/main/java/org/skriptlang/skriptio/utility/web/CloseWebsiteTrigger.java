package org.skriptlang.skriptio.utility.web;

import ch.njol.skript.lang.TriggerItem;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.event.VisitWebsiteEvent;

/**
 * Closes the website response after the handler finishes, including after delayed sections.
 */
public final class CloseWebsiteTrigger extends TriggerItem {

    @Override
    protected boolean run(Event event) {
        if (event instanceof VisitWebsiteEvent visit) {
            if (visit.isCancelled()) {
                visit.getExchange().close();
            } else {
                visit.closeResponse();
            }
        }
        return true;
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "close website response";
    }

}
