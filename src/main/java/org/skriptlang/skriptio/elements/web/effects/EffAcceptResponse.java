package org.skriptlang.skriptio.elements.web.effects;

import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.elements.web.sections.SecOpenRequest;
import org.skriptlang.skriptio.utility.Readable;
import org.skriptlang.skriptio.utility.web.IncomingResponse;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Stack;
import java.util.WeakHashMap;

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

    private static final Map<Event, Stack<IncomingResponse>> responseMap = Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public boolean init(Expression<?>[] expressions, int matchedPattern, Kleenean delayed,
                        SkriptParser.ParseResult result) {
        return true;
    }

    @Override
    protected void execute(@NotNull Event event) {
        OutgoingRequest request = SecOpenRequest.getCurrentRequest(event);
        if (request == null) {
            return;
        }
        try {
            request.exchange().connect();
        } catch (IOException ex) {
            SkriptIO.error(ex);
            return;
        }
        push(event, new IncomingResponse(request.exchange()));
    }

    @Override
    public @NotNull String toString(Event event, boolean debug) {
        return "accept the response";
    }

    public static Readable getCurrentResponse(Event event) {
        if (event == null) {
            return null;
        }
        synchronized (responseMap) {
            Stack<IncomingResponse> stack = responseMap.get(event);
            return stack == null || stack.isEmpty() ? null : stack.peek();
        }
    }

    private static void push(Event event, IncomingResponse request) {
        if (event == null || request == null) {
            return;
        }
        synchronized (responseMap) {
            responseMap.computeIfAbsent(event, ignored -> new Stack<>()).push(request);
        }
    }

    public static void pop(Event event) {
        if (event == null) {
            return;
        }
        IncomingResponse response;
        synchronized (responseMap) {
            Stack<IncomingResponse> stack = responseMap.get(event);
            if (stack == null || stack.isEmpty()) {
                return;
            }
            response = stack.pop();
            if (stack.isEmpty()) {
                responseMap.remove(event);
            }
        }
        response.close();
    }

}
