package org.skriptlang.skriptio;

import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.HierarchicalAddonModule;
import org.skriptlang.skript.addon.SkriptAddon;

import java.util.List;

public final class SkriptIOModule extends HierarchicalAddonModule {

    @Override
    public Iterable<AddonModule> children() {
        return List.of(
                new CommonModule(this),
                new FileModule(this),
                new WebModule(this)
        );
    }

    @Override
    protected void loadSelf(SkriptAddon addon) {
    }

    @Override
    public String name() {
        return "skript-io";
    }

}
