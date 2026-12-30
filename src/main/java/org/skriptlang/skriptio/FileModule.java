package org.skriptlang.skriptio;

import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.HierarchicalAddonModule;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skriptio.elements.file.conditions.*;
import org.skriptlang.skriptio.elements.file.effects.*;
import org.skriptlang.skriptio.elements.file.expressions.*;
import org.skriptlang.skriptio.elements.file.sections.*;

public final class FileModule extends HierarchicalAddonModule {

    public FileModule(AddonModule parentModule) {
        super(parentModule);
    }

    @Override
    protected void loadSelf(SkriptAddon addon) {
        register(addon,
                CondFileExists::register,
                EffCreateDirectory::register,
                EffDeleteFile::register,
                EffMoveFile::register,
                EffRenameFile::register,
                ExprCurrentFile::register,
                ExprFileInDirectory::register,
                ExprFilesInDirectory::register,
                ExprLineOfFile::register,
                ExprLinesOfFile::register,
                ExprSizeOfFile::register,
                ExprSizeOfPath::register,
                SecCreateFile::register,
                SecEditFile::register,
                SecReadFile::register
        );
    }

    @Override
    public String name() {
        return "file";
    }

}
