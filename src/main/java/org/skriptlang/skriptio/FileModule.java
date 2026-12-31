package org.skriptlang.skriptio;

import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.HierarchicalAddonModule;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skriptio.elements.file.conditions.CondFileExists;
import org.skriptlang.skriptio.elements.file.effects.EffCopyFile;
import org.skriptlang.skriptio.elements.file.effects.EffCreateDirectory;
import org.skriptlang.skriptio.elements.file.effects.EffDeleteFile;
import org.skriptlang.skriptio.elements.file.effects.EffMoveFile;
import org.skriptlang.skriptio.elements.file.effects.EffRenameFile;
import org.skriptlang.skriptio.elements.file.expressions.*;
import org.skriptlang.skriptio.elements.file.sections.SecCreateFile;
import org.skriptlang.skriptio.elements.file.sections.SecEditFile;
import org.skriptlang.skriptio.elements.file.sections.SecReadFile;

public final class FileModule extends HierarchicalAddonModule {

    public FileModule(AddonModule parentModule) {
        super(parentModule);
    }

    @Override
    protected void loadSelf(SkriptAddon addon) {
        register(addon,
                CondFileExists::register,
                EffCopyFile::register,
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
