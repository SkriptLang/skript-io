package org.skriptlang.skriptio.elements.web.sections;

import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.EffectSection;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.lang.SyntaxStringBuilder;
import ch.njol.skript.lang.TriggerItem;
import ch.njol.util.Kleenean;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;
import org.skriptlang.skriptio.SkriptIO;
import org.skriptlang.skriptio.utility.CloseTrigger;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

import java.net.URI;
import java.util.List;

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

    protected Expression<URI> pathExpression;

    @Override
    @SuppressWarnings("unchecked")
    public boolean init(Expression<?> @NotNull [] expressions, int matchedPattern, @NotNull Kleenean kleenean,
                        @NotNull ParseResult result, @Nullable SectionNode sectionNode,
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
                    SkriptIO.runtime().web().popResponse(e);
                    SkriptIO.runtime().web().popRequest(event);
                    return super.run(e);
                }
            });
            SkriptIO.runtime().web().pushRequest(event, request);
            TriggerItem.walk(first, event); // execute the section now
            return null; // the pop is done in our close trigger
        } else {
            try {
                SkriptIO.runtime().web().pushRequest(event, request);
                TriggerItem.walk(first, event); // execute the section now
            } finally {
                SkriptIO.runtime().web().popResponse(event);
                SkriptIO.runtime().web().popRequest(event);
                request.close();
            }
            return walk(event, false);
        }
    }

    protected OutgoingRequest createRequest(URI uri) {
        if (!uri.isAbsolute() || uri.getHost() == null) {
            SkriptIO.error("Invalid web request URL: " + uri);
            return null;
        }
        String scheme = uri.getScheme();
        if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
            SkriptIO.error("Only http and https web requests are supported: " + uri);
            return null;
        }
        OutgoingRequest request = new OutgoingRequest(uri);
        request.setContentType("text/html; charset=utf-8");
        return request;
    }

    @Override
    public @NotNull String toString(@Nullable Event event, boolean debug) {
        return new SyntaxStringBuilder(event, debug)
                .append("open web request to", pathExpression)
                .toString();
    }

}
