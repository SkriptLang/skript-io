package org.skriptlang.skript_io.format;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class JsonFormat extends Format<Map<String, Object>> {

    protected static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() { }.getType();
    protected static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    protected static final Gson PRETTY_GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    public JsonFormat() {
        this("Json", "json");
    }

    @SuppressWarnings("unchecked")
    protected JsonFormat(String name, String pattern) {
        super(name, (Class<Map<String, Object>>) (Object) Map.class, pattern);
    }

    @Override
    protected @Nullable Map<String, Object>[] from(InputStream stream) throws IOException {
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, Object> map = GSON.fromJson(reader, MAP_TYPE);
            return new Map[]{map};
        } catch (JsonParseException ex) {
            throw new IOException("Invalid JSON content", ex);
        }
    }

    @Override
    protected void to(OutputStream stream, Map<String, Object> value) throws IOException {
        try (Writer writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
            GSON.toJson(value, MAP_TYPE, writer);
        }
    }

}
