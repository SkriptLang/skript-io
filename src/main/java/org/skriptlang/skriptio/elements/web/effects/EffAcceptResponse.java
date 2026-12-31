package org.skriptlang.skriptio.elements.web.effects;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.web.IncomingResponse;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

@Name("Expect Response")
@Description("""
    Notifies a connection that you expect a response (and waits for it).
    
    Accepting a response marks the outgoing connection as complete
    (e.g. you cannot send more data in the request) and anything waiting to be sent will be dispatched.
    """)
@Example("""
    open a request to https://skriptlang.org:
        expect the response
        broadcast the response's content
    """)
@Example("""
    open a request to http://my-api-here:
        set the request's json content to {_data::*}
        accept the response
        set {_result::*} to the response's json content
    # {_result::*} is available here
    """)
@Since("1.0.0")
public class EffAcceptResponse extends Effect {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(EffAcceptResponse.class, EffAcceptResponse::new,
                "accept [the|a] response",
                "expect [the|a] response",
                "await [the|a] response",
                "wait for [the|a] response"));
    }

    @Override
    public boolean init(Expression<?>[] expressions, int matchedPattern, Kleenean delayed,
                        ParseResult result) {
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        OutgoingRequest request = SkriptIO.runtime().web().currentRequest(event);
        if (request == null) {
            return;
        }
        IncomingResponse response = SkriptIO.runtime().web().send(request);
        if (response != null) {
            SkriptIO.runtime().web().pushResponse(event, response);
        }
    }

    @Override
    public @NotNull String toString(Event event, boolean debug) {
        return "accept the response";
    }

}
