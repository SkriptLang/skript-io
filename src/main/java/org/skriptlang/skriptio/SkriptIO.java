package org.skriptlang.skriptio;

import ch.njol.skript.Skript;
import ch.njol.skript.util.Version;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skriptio.path.ResourcePath;
import org.skriptlang.skriptio.runtime.SkriptIORuntime;

import java.io.File;
import java.io.IOError;
import java.net.URI;
import java.util.logging.Level;

public class SkriptIO extends JavaPlugin {

    private static SkriptIO instance;
    private static SkriptIORuntime runtime;
    public static final Version MINIMUM_SUPPORTED_SK_VERSION = new Version(2, 17, 2);
    public static final URI ROOT = URI.create("/");
    private SkriptAddon addon;

    public static @NotNull SkriptIORuntime runtime() {
        if (runtime == null) {
            throw new IllegalStateException("SkriptIO is not enabled");
        }
        return runtime;
    }

    /**
     * Resolves a URI as a local file within the runtime path policy.
     *
     * @param path the path to resolve
     * @return the resolved file, or null if the path is invalid or not allowed
     */
    public static File file(URI path) {
        ResourcePath resourcePath = ResourcePath.of(path);
        if (resourcePath == null) {
            SkriptIO.error("Invalid path: " + path);
            return null;
        }
        File file = runtime().paths().resolveFile(resourcePath);
        if (file == null) {
            SkriptIO.error("Path is not allowed: " + path);
        }
        return file;
    }

    /**
     * Resolves a URI as a local file within the runtime path policy without logging errors.
     */
    public static File fileNoError(URI path) {
        ResourcePath resourcePath = ResourcePath.of(path);
        if (resourcePath == null) {
            return null;
        }
        return runtime().paths().resolveFile(resourcePath);
    }

    /**
     * Parses and normalizes a URI string.
     *
     * @param path the path string
     * @return the normalized URI, or null if the string is invalid
     */
    public static URI uri(String path) {
        ResourcePath resourcePath = ResourcePath.parse(path);
        return resourcePath == null ? null : resourcePath.uri();
    }

    /**
     * Logs an error message
     * @param message The message
     */
    public static void error(String message) {
        instance.getLogger().log(Level.SEVERE, message);
    }

    /**
     * Logs an exception
     * @param throwable The exception
     */
    public static void error(Throwable throwable) {
        instance.getLogger().log(Level.SEVERE, "An error occurred in skript-io.", throwable);
    }

    public static SkriptIO getInstance() {
        return instance;
    }

    @Override
    public void onDisable() {
        if (runtime != null) {
            runtime.close();
            runtime = null;
        }
        addon = null;
        instance = null;
    }

    @Override
    public void onEnable() {
        instance = this;
        PluginManager manager = getServer().getPluginManager();

        if (Skript.getVersion().isSmallerThan(MINIMUM_SUPPORTED_SK_VERSION)) {
            getLogger().severe("You are running an unsupported version of Skript. Please update to at least Skript " + MINIMUM_SUPPORTED_SK_VERSION);
            manager.disablePlugin(this);
            return;
        }

        runtime = new SkriptIORuntime();
        new Metrics(this, 36397);
        addon = Skript.instance().registerAddon(getClass(), getName());
        addon.loadModules(new SkriptIOModule());
    }

    public static void throwSafe(Throwable throwable) {
        if (throwable == null) {
            throw new RuntimeException();
        }
        if (throwable instanceof IOError || throwable instanceof Exception) {
            throwUncheckedException(throwable);
        } else {
            throw new RuntimeException(throwable);
        }
    }

    @SuppressWarnings("unchecked")
    private static <Unknown extends Throwable> void throwUncheckedException(Throwable exception) throws Unknown {
        throw (Unknown) exception;
    }

}
