package org.skriptlang.skriptio;

import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.HierarchicalAddonModule;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skriptio.elements.common.effects.*;
import org.skriptlang.skriptio.elements.common.expressions.ExprContentOfResource;
import org.skriptlang.skriptio.elements.common.expressions.ExprErrorMessage;
import org.skriptlang.skriptio.elements.common.sections.EffSecCatch;
import org.skriptlang.skriptio.elements.common.sections.EffSecTry;
import org.skriptlang.skriptio.elements.common.sections.SecRunOnIoThread;
import org.skriptlang.skriptio.format.*;

public final class CommonModule extends HierarchicalAddonModule {

    private final Types types = new Types();

    public CommonModule(AddonModule parentModule) {
        super(parentModule);
    }

    @Override
    protected void initSelf(SkriptAddon addon) {
        types.registerTypes();
        types.registerFileFormats();
        types.registerComparators();
        types.registerConverters();
        types.registerPathArithmetic();
        types.registerErrorTypes();
        types.loadFormats(
                new GZipFormat(),
                new YamlFormat(),
                new JsonFormat(),
                new PrettyJsonFormat(),
                new URLEncodedFormat(),
                new Base64EncodedFormat(),
                new HTMLEncodedFormat()
        );
    }

    @Override
    protected void loadSelf(SkriptAddon addon) {
        IoFunctions.registerFunctions(addon);
        register(addon,
                EffEncode::register,
                EffIndexedSet::register,
                EffReverseIndexedSet::register,
                EffThrow::register,
                EffTransfer::register,
                ExprContentOfResource::register,
                ExprErrorMessage::register,
                EffSecCatch::register,
                EffSecTry::register,
                SecRunOnIoThread::register
        );
    }

    @Override
    public String name() {
        return "common";
    }

}
