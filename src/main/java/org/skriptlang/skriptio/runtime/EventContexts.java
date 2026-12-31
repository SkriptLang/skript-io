package org.skriptlang.skriptio.runtime;

import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Maps events to their contexts and removes empty contexts.
 * Weak keys let unused events be collected.
 */
public final class EventContexts {

    private final Map<Event, EventContext> contexts = Collections.synchronizedMap(new WeakHashMap<>());

    EventContext get(Event event) {
        synchronized (contexts) {
            return contexts.computeIfAbsent(event, ignored -> new EventContext());
        }
    }

    @Nullable EventContext find(Event event) {
        synchronized (contexts) {
            return contexts.get(event);
        }
    }

    void releaseIfEmpty(Event event) {
        synchronized (contexts) {
            EventContext context = contexts.get(event);
            if (context != null && context.isEmpty()) {
                contexts.remove(event, context);
            }
        }
    }

    List<EventContext> snapshot() {
        synchronized (contexts) {
            return new ArrayList<>(contexts.values());
        }
    }

    void clear() {
        synchronized (contexts) {
            contexts.clear();
        }
    }

}
