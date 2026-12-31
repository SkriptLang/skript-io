package org.skriptlang.skriptio.format;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class URLEncodedFormat extends Format<String> {

    public URLEncodedFormat() {
        super("URLEncoded", String.class, "url[- ]escaped?");
    }

    @Override
    protected String from(InputStream stream) throws IOException {
        String encoded = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        try {
            return URLDecoder.decode(encoded, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid URL-encoded content", ex);
        }
    }

    @Override
    protected void to(OutputStream stream, String value) throws IOException {
        String encoded = URLEncoder.encode(value, StandardCharsets.UTF_8);
        stream.write(encoded.getBytes(StandardCharsets.UTF_8));
    }

}
