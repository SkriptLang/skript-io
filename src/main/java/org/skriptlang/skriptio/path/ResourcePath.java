package org.skriptlang.skriptio.path;

import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

/**
 * A normalized path used for local files and web resources.
 * A path can be relative, absolute, or a remote URI.
 */
public final class ResourcePath {

    private final URI uri;

    private ResourcePath(URI uri) {
        this.uri = uri;
    }

    /**
     * Parses and normalizes a path string.
     *
     * @return the path, or null if the string is not a valid path
     */
    public static @Nullable ResourcePath parse(@Nullable String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }
        try {
            Path local = Paths.get(input);
            if (local.isAbsolute()) {
                return of(local);
            }
        } catch (IllegalArgumentException ignored) {
        }
        try {
            return new ResourcePath(new URI(input.replace(File.separatorChar, '/')).normalize());
        } catch (URISyntaxException | IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * Wraps and normalizes a URI as a path.
     */
    public static @Nullable ResourcePath of(@Nullable URI uri) {
        if (uri == null) {
            return null;
        }
        return new ResourcePath(uri.normalize());
    }

    /**
     * Wraps a file path as a path.
     */
    public static @Nullable ResourcePath of(@Nullable File file) {
        return file == null ? null : of(file.toPath());
    }

    /**
     * Wraps a file-system path as a path.
     */
    public static @Nullable ResourcePath of(@Nullable Path path) {
        if (path == null) {
            return null;
        }
        return of(path.toUri());
    }

    public URI uri() {
        return uri;
    }

    public @Nullable String scheme() {
        return uri.getScheme();
    }

    public boolean isRemote() {
        String scheme = scheme();
        return scheme != null && !scheme.equalsIgnoreCase("file");
    }

    public boolean isLocalFile() {
        return !isRemote();
    }

    public @Nullable String path() {
        return uri.getPath();
    }

    public boolean endsWithSeparator() {
        String path = path();
        return path != null && path.endsWith("/");
    }

    /**
     * Appends the child path to this path. A separator is only removed when the base already ends with one.
     */
    public @Nullable ResourcePath resolve(@Nullable ResourcePath child) {
        return appendChild(child, false);
    }

    /**
     * Joins the child path onto this path as a child segment.
     */
    public @Nullable ResourcePath join(@Nullable ResourcePath child) {
        return appendChild(child, true);
    }

    private @Nullable ResourcePath appendChild(@Nullable ResourcePath child, boolean ensureSeparator) {
        if (child == null) {
            return null;
        }
        if (child.isRemote()) {
            return child;
        }
        String base = uri.toString();
        String childPath = child.path();
        if (childPath == null || childPath.isEmpty()) {
            return this;
        }
        if (base.endsWith("/")) {
            childPath = childPath.replaceFirst("^/+", "");
        } else if (ensureSeparator && !childPath.startsWith("/")) {
            childPath = "/" + childPath;
        }
        return parse(base + childPath);
    }

    /**
     * Returns the path of the child relative to this path.
     */
    public @Nullable ResourcePath relativize(@Nullable ResourcePath child) {
        if (child == null) {
            return null;
        }
        return of(uri.relativize(child.uri));
    }

    /**
     * Appends text to the end of this path.
     */
    public @Nullable ResourcePath append(@Nullable String text) {
        if (text == null) {
            return null;
        }
        return parse(uri.toString() + text);
    }

    public String toString() {
        return uri.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ResourcePath that)) return false;
        return Objects.equals(uri, that.uri);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uri);
    }

}
