package org.skriptlang.skript_io.utility;

import org.skriptlang.skript_io.SkriptIO;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class ResourceTransfer {

    private ResourceTransfer() {
    }

    public static void transfer(Readable source, Writable target) {
        try (InputStream input = source.acquireReader();
             OutputStream output = target.acquireWriter()) {
            input.transferTo(output);
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

    public static void transfer(File source, Writable target) {
        if (source == null || target == null || !source.isFile()) {
            return;
        }
        try (InputStream input = new FileInputStream(source);
             OutputStream output = target.acquireWriter()) {
            input.transferTo(output);
        } catch (IOException ex) {
            SkriptIO.error(ex);
        }
    }

}
