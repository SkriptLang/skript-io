package org.skriptlang.skriptio.utility;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.skriptlang.skriptio.utility.file.FileController.READ;
import static org.skriptlang.skriptio.utility.file.FileController.WRITE;

public class FileControllerTest {

    @Test
    public void modeTest() {
        int mode = READ;
        assertTrue((mode & READ) == READ);
        assertFalse((mode & WRITE) == WRITE);
        mode = WRITE;
        assertFalse((mode & READ) == READ);
        assertTrue((mode & WRITE) == WRITE);
        mode = READ | WRITE;
        assertTrue((mode & READ) == READ);
        assertTrue((mode & WRITE) == WRITE);
    }

    @Test
    public void uriIpTest() {
        assertNotNull(URI.create("localhost"));
        assertNotNull(URI.create("0.0.0.0"));
        assertNotNull(URI.create("http://192.168.178.1"));
        assertNotNull(URI.create("http://0.0.0.0:25565"));
    }

}
