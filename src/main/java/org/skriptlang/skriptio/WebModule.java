package org.skriptlang.skriptio;

import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.HierarchicalAddonModule;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skriptio.elements.web.effects.EffAcceptResponse;
import org.skriptlang.skriptio.elements.web.effects.EffCloseServer;
import org.skriptlang.skriptio.elements.web.expressions.*;
import org.skriptlang.skriptio.elements.web.sections.SecOpenRequest;
import org.skriptlang.skriptio.elements.web.sections.SecOpenServer;

public final class WebModule extends HierarchicalAddonModule {

    public WebModule(AddonModule parentModule) {
        super(parentModule);
    }

    @Override
    protected void loadSelf(SkriptAddon addon) {
        register(addon,
                EffAcceptResponse::register,
                EffCloseServer::register,
                ExprContentTypeOfRequest::register,
                ExprCurrentWebsite::register,
                ExprHeaderOfRequest::register,
                ExprIncomingRequest::register,
                ExprIncomingResponse::register,
                ExprMethodOfRequest::register,
                ExprOutgoingRequest::register,
                ExprOutgoingResponse::register,
                ExprPathOfRequest::register,
                ExprQueryParameterOfRequest::register,
                ExprSourceOfRequest::register,
                ExprStatusCode::register,
                LitContentType::register,
                SecOpenRequest::register,
                SecOpenServer::register
        );
    }

    @Override
    public String name() {
        return "web";
    }

}
