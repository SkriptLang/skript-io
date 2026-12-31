package org.skriptlang.skriptio.path;

import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

/**
 * Resolves local file paths inside an allowed root directory.
 * Remote URIs and paths outside the root are rejected.
 */
public final class PathPolicy {

    private final Path root;
    private final Path realRoot;
    private final boolean allowSymlinks;

    public PathPolicy(Path root) {
        this(root, false);
    }

    public PathPolicy(Path root, boolean allowSymlinks) {
        this.root = Objects.requireNonNull(root).toAbsolutePath().normalize();
        this.allowSymlinks = allowSymlinks;
        Path real = this.root;
        try {
            real = this.root.toRealPath();
        } catch (IOException ignored) {
        }
        this.realRoot = real;
    }

    public Path root() {
        return root;
    }

    public boolean allowSymlinks() {
        return allowSymlinks;
    }

    /**
     * Resolves a path to a local file-system path.
     * Returns null when the path is remote, invalid, outside the root, or points through a symlink that is not allowed.
     */
    public @Nullable Path resolveLocal(@Nullable ResourcePath path) {
        if (path == null || !path.isLocalFile()) {
            return null;
        }
        try {
            URI uri = path.uri();
            Path requested;
            if (uri.getScheme() != null && uri.getScheme().equalsIgnoreCase("file")) {
                requested = Paths.get(uri).toAbsolutePath().normalize();
            } else {
                String raw = path.path();
                if (raw == null || raw.isEmpty()) {
                    return null;
                }
                Path candidate = Paths.get(raw);
                requested = (candidate.isAbsolute() ? candidate : root.resolve(candidate)).normalize();
            }
            if (!requested.startsWith(root)) {
                return null;
            }
            if (!isSafeSymlinkPath(requested)) {
                return null;
            }
            return requested;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public @Nullable File resolveFile(@Nullable ResourcePath path) {
        Path resolved = resolveLocal(path);
        return resolved == null ? null : resolved.toFile();
    }

    public boolean isAllowed(@Nullable ResourcePath path) {
        return resolveLocal(path) != null;
    }

    private boolean isSafeSymlinkPath(Path target) {
        Path relative = root.relativize(target);
        Path current = root;
        for (Path segment : relative) {
            current = current.resolve(segment);
            if (Files.isSymbolicLink(current)) {
                if (!allowSymlinks) {
                    return false;
                }
                try {
                    if (!current.toRealPath().startsWith(realRoot)) {
                        return false;
                    }
                } catch (IOException ex) {
                    return false;
                }
            }
        }
        if (allowSymlinks && Files.exists(target)) {
            try {
                return target.toRealPath().startsWith(realRoot);
            } catch (IOException ex) {
                return false;
            }
        }
        return true;
    }

}
