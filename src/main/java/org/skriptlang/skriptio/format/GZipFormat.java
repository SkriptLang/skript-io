package org.skriptlang.skriptio.format;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class GZipFormat extends Format<String> {

    public GZipFormat() {
        super("GZip", String.class, "g?zip");
    }

    @Override
    protected String from(InputStream stream) throws IOException {
        try (GZIPInputStream input = new GZIPInputStream(stream)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Override
    protected void to(OutputStream stream, String value) throws IOException {
        try (GZIPOutputStream output = new GZIPOutputStream(stream)) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
        }
    }

    @Override
    public Charset charset() {
        return StandardCharsets.ISO_8859_1;
    }

}
