package org.skriptlang.skript_io.format;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class PrettyJsonFormat extends JsonFormat {

    public PrettyJsonFormat() {
        super("PrettyJson", "(pretty|formatted) json");
    }

    @Override
    protected void to(OutputStream stream, Map<String, Object> value) throws IOException {
        try (Writer writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
            PRETTY_GSON.toJson(value, MAP_TYPE, writer);
        }
    }

}
