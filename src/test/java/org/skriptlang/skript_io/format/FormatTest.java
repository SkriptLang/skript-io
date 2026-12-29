package org.skriptlang.skript_io.format;

import org.junit.Test;
import org.skriptlang.skript_io.utility.Readable;
import org.skriptlang.skript_io.utility.ResourceTransfer;
import org.skriptlang.skript_io.utility.Writable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class FormatTest {

    @Test
    public void jsonRoundTrip() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("key", "value");
        source.put("number", 5.5);

        String encoded = Writable.format(new JsonFormat(), source);
        Map<String, Object> decoded = new JsonFormat()
                .from(Readable.simple(new ByteArrayInputStream(encoded.getBytes(StandardCharsets.UTF_8))))[0];

        assertEquals("value", decoded.get("key"));
        assertEquals(5.5, ((Number) decoded.get("number")).doubleValue(), 0.0);
    }

    @Test
    public void prettyJsonIsMultiline() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("key", "value");

        String encoded = Writable.format(new PrettyJsonFormat(), source);

        assertNotNull(encoded);
        assertTrue(encoded.contains("\n"));
    }

    @Test
    public void resourceTransferIsSynchronous() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Readable source = Readable.simple(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));
        Writable target = Writable.simple(output);

        ResourceTransfer.transfer(source, target);

        assertEquals("hello", output.toString(StandardCharsets.UTF_8));
    }

}
