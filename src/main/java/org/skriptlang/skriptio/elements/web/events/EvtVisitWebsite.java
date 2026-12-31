package org.skriptlang.skriptio.elements.web.events;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptEvent;
import ch.njol.skript.lang.SkriptParser;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

import static org.skriptlang.skriptio.elements.web.events.EvtVisitWebsite.*;

@Name(NAME)
@Description(DESCRIPTION)
@Example("""
    on website visit:
        set the status code to 200
    """)
@Since(SINCE)
public class EvtVisitWebsite extends SkriptEvent {

    protected static final String SINCE = "1.0.0", NAME = "Visit Website", DESCRIPTION = """
        Called when a website running from this server is visited.
        This could be from a browser asking for a page or a web request.
        
        While requests can be read and responded to in this event listener,
        it is much safer to use the dedicated website section.""";

    public EvtVisitWebsite() {
    }

    @Override
    public boolean init(Literal<?>[] args, int matchedPattern, SkriptParser.ParseResult parser) {
        return true;
    }

    @Override
    public boolean check(Event e) {
        return true;
    }

    @Override
    public @NotNull String toString(Event e, boolean debug) {
        return "website visit";
    }

}
