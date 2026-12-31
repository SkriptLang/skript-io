package org.skriptlang.skriptio.elements.web.sections;

import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.EffectSection;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.skript.lang.TriggerItem;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.elements.web.effects.EffAcceptResponse;
import org.skriptlang.skriptio.utility.CloseTrigger;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Name("Send Web Request")
@Description("""
    Prepares an HTTP request to be sent to a website URL. This may have content written to it.
    
    Once the request has been dispatched, the response can be read using the `accept the response` section.""")
@Example("""
        open a web request to https://skriptlang.org:
            set the request's method to "GET"
            await the response
            broadcast the response's text content
        """)
@Example("""
        open an http request to http://my-api-here:
            set the request's json content to {_data::*}
        """)
@Since("1.0.0")
public class SecOpenRequest extends EffectSection {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.SECTION, SyntaxInfo.simple(SecOpenRequest.class, SecOpenRequest::new,
                "(open|send) ([a] web|[an] http) request [to] %path%"));
    }

    private static final Map<Event, Stack<OutgoingRequest>> requestMap = Collections.synchronizedMap(new WeakHashMap<>());

    protected Expression<URI> pathExpression;

    public static OutgoingRequest getCurrentRequest(Event event) {
        if (event == null) {
            return null;
        }
        synchronized (requestMap) {
            Stack<OutgoingRequest> stack = requestMap.get(event);
            return stack == null || stack.isEmpty() ? null : stack.peek();
        }
    }

    private static void push(Event event, OutgoingRequest request) {
        if (event == null || request == null) {
            return;
        }
        synchronized (requestMap) {
            requestMap.computeIfAbsent(event, ignored -> new Stack<>()).push(request);
        }
    }

    private static void pop(Event event) {
        if (event == null) {
            return;
        }
        synchronized (requestMap) {
            Stack<OutgoingRequest> stack = requestMap.get(event);
            if (stack == null) {
                return;
            }
            stack.pop();
            if (stack.isEmpty()) {
                requestMap.remove(event);
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        SkriptParser.@NotNull ParseResult result, @Nullable SectionNode sectionNode,
                        @Nullable List<TriggerItem> list) {
        if (!hasSection()) {
            return false;
        }
        pathExpression = (Expression<URI>) expressions[0];
        assert sectionNode != null;
        loadOptionalCode(sectionNode);
        if (last != null) {
            last.setNext(null);
        }
        getParser().setHasDelayBefore(Kleenean.TRUE);
        return true;
    }

    @Override
    protected @Nullable TriggerItem walk(@NotNull Event event) {
        URI uri = pathExpression.getSingle(event);
        if (uri == null) {
            return walk(event, false);
        }
        if (!Skript.getInstance().isEnabled()) {
            return walk(event, false);
        }
        OutgoingRequest request = createRequest(uri);
        if (request == null || first == null) {
            return walk(event, false);
        }
        if (last != null) {
            last.setNext(new CloseTrigger(request, walk(event, false)) {
                @Override
                protected boolean run(Event e) {
                    EffAcceptResponse.pop(e);
                    pop(event);
                    return super.run(e);
                }
            });
            push(event, request);
            TriggerItem.walk(first, event); // execute the section now
            return null; // the pop is done in our close trigger
        } else {
            try {
                push(event, request);
                TriggerItem.walk(first, event); // execute the section now
            } finally {
                EffAcceptResponse.pop(event);
                pop(event);
                request.close();
            }
            return walk(event, false);
        }
    }

    protected OutgoingRequest createRequest(URI uri) {
        URL url;
        try {
            url = uri.toURL();
        } catch (MalformedURLException e) {
            SkriptIO.error(e);
            return null;
        }
        OutgoingRequest request;
        try {
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Content-Type", "text/html; charset=utf-8");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setInstanceFollowRedirects(true);
            connection.setDoOutput(true);
            request = new OutgoingRequest(connection, new AtomicBoolean(false));
        } catch (IOException e) {
            SkriptIO.error(e);
            return null;
        }
        return request;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return "open web request to " + pathExpression.toString(event, debug);
    }

}
