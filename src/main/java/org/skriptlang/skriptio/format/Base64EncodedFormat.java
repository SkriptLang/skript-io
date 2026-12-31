package org.skriptlang.skriptio.format;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64EncodedFormat extends Format<String> {

    public Base64EncodedFormat() {
        super("Base64Encoded", String.class, "base ?64 (de|en)coded");
    }

    @Override
    protected String from(InputStream stream) throws IOException {
        try (InputStream input = Base64.getMimeDecoder().wrap(stream)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Override
    protected void to(OutputStream stream, String value) throws IOException {
        try (OutputStream output = Base64.getEncoder().wrap(stream)) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
        }
    }

}
