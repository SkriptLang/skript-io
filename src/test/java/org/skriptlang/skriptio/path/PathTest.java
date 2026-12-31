package org.skriptlang.skriptio.path;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PathTest {

    @Test
    public void parseNormalizesPaths() {
        assertEquals("file.txt", ResourcePath.parse("./folder/../file.txt").toString());
        assertEquals("website/", ResourcePath.parse("./website/").toString());
        assertEquals("https://example.com/page/", ResourcePath.parse("https://example.com/a/../page/").toString());
    }

    @Test
    public void pathsKnowRemoteFromLocal() {
        ResourcePath remote = ResourcePath.parse("https://example.com/file.txt");
        ResourcePath local = ResourcePath.parse("./file.txt");

        assertNotNull(remote);
        assertNotNull(local);
        assertTrue(remote.isRemote());
        assertFalse(local.isRemote());
        assertTrue(local.isLocalFile());
    }

    @Test
    public void resolveAndJoinPaths() {
        assertEquals("folder/file.txt",
                ResourcePath.parse("./folder").join(ResourcePath.parse("file.txt")).toString());
        assertEquals("folder/file.txt",
                ResourcePath.parse("./folder/").resolve(ResourcePath.parse("/file.txt")).toString());
        assertEquals("https://example.com/a/b.txt",
                ResourcePath.parse("https://example.com/a/").join(ResourcePath.parse("b.txt")).toString());
    }

    @Test
    public void policyKeepsFilesInsideRoot() throws IOException {
        Path temp = Files.createTempDirectory("skriptio-path-test");
        try {
            Path root = Files.createDirectories(temp.resolve("root"));
            PathPolicy policy = new PathPolicy(root);

            assertEquals(root.resolve("file.txt"), policy.resolveLocal(ResourcePath.parse("file.txt")));
            assertEquals(root.resolve("sub/file.txt"), policy.resolveLocal(ResourcePath.parse("sub/./file.txt")));
            assertNull(policy.resolveLocal(ResourcePath.parse("../outside.txt")));
            assertNull(policy.resolveLocal(ResourcePath.of(temp.resolve("outside.txt"))));
            assertNull(policy.resolveLocal(ResourcePath.parse("https://example.com/file.txt")));
            assertTrue(policy.resolveLocal(ResourcePath.parse("sub/")) != null);
        } finally {
            deleteRecursively(temp);
        }
    }

    @Test
    public void policyRejectsSymlinksByDefault() throws IOException {
        Path temp = Files.createTempDirectory("skriptio-symlink-test");
        try {
            Path root = Files.createDirectories(temp.resolve("root"));
            Path target = Files.createDirectories(temp.resolve("target"));
            Path link = root.resolve("link");
            try {
                Files.createSymbolicLink(link, target);
            } catch (UnsupportedOperationException | IOException ex) {
                return;
            }
            PathPolicy policy = new PathPolicy(root);
            assertNull(policy.resolveLocal(ResourcePath.parse("link/file.txt")));
            PathPolicy permissive = new PathPolicy(root, true);
            assertNull(permissive.resolveLocal(ResourcePath.parse("link/file.txt")));
        } finally {
            deleteRecursively(temp);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        try (var paths = Files.walk(path)) {
            for (Path entry : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(entry);
            }
        }
    }

}
