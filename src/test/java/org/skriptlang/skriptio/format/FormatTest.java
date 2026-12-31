package org.skriptlang.skriptio.format;

import org.junit.jupiter.api.Test;
import org.skriptlang.skriptio.utility.Readable;
import org.skriptlang.skriptio.utility.ResourceTransfer;
import org.skriptlang.skriptio.utility.Writable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FormatTest {

    private static <T> T decode(Format<T> format, String encoded) {
        return format.from(Readable.simple(new ByteArrayInputStream(encoded.getBytes(format.charset()))));
    }

    private static <T> T roundTrip(Format<T> format, T value) {
        return decode(format, Writable.format(format, value));
    }

    @Test
    public void jsonRoundTrip() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("key", "café");
        source.put("number", 5.5);
        source.put("enabled", true);
        source.put("items", List.of("a", "b"));

        Map<String, Object> decoded = roundTrip(new JsonFormat(), source);

        assertEquals("café", decoded.get("key"));
        assertEquals(5.5, ((Number) decoded.get("number")).doubleValue(), 0.0);
        assertEquals(true, decoded.get("enabled"));
        assertEquals(List.of("a", "b"), decoded.get("items"));
    }

    @Test
    public void jsonEmptyInputReturnsNull() {
        assertNull(decode(new JsonFormat(), ""));
    }

    @Test
    public void prettyJsonIsMultilineAndRoundTrips() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("key", "value");
        source.put("nested", Map.of("number", 1));

        String encoded = Writable.format(new PrettyJsonFormat(), source);
        assertNotNull(encoded);
        assertTrue(encoded.contains("\n"));

        Map<String, Object> decoded = decode(new PrettyJsonFormat(), encoded);
        assertEquals("value", decoded.get("key"));
    }

    @Test
    public void yamlRoundTrip() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("name", "café");
        source.put("items", new ArrayList<>(List.of("a", "b")));
        Map<String, Object> child = new LinkedHashMap<>();
        child.put("flag", true);
        source.put("child", child);

        Map<String, Object> decoded = roundTrip(new YamlFormat(), source);

        assertEquals("café", decoded.get("name"));
        assertEquals(List.of("a", "b"), decoded.get("items"));
        assertEquals(true, ((Map<?, ?>) decoded.get("child")).get("flag"));
    }

    @Test
    public void base64RoundTrip() {
        Base64EncodedFormat format = new Base64EncodedFormat();
        String value = "héllo\nworld & more 😀";

        String encoded = Writable.format(format, value);
        assertEquals(value, decode(format, encoded));
        assertEquals(value, decode(format, "\n " + encoded + " \n"));
    }

    @Test
    public void urlRoundTrip() {
        URLEncodedFormat format = new URLEncodedFormat();
        String value = "hello world & more/ä\nnext=1";

        String encoded = Writable.format(format, value);
        assertTrue(encoded.contains("%"));
        assertEquals(value, decode(format, encoded));
    }

    @Test
    public void gzipRoundTrip() {
        GZipFormat format = new GZipFormat();
        String value = "héllo gzip\n".repeat(20);

        String encoded = Writable.format(format, value);
        assertFalse(value.equals(encoded));
        assertEquals(value, decode(format, encoded));
    }

    @Test
    public void htmlEscapesAndUnescapes() {
        HTMLEncodedFormat format = new HTMLEncodedFormat();
        String value = "<script>alert(\"café & 😀\")</script>\n";

        String encoded = Writable.format(format, value);
        assertTrue(encoded.contains("&lt;"));
        assertTrue(encoded.contains("&amp;"));
        assertTrue(encoded.contains("&quot;"));
        assertTrue(encoded.contains("&eacute;"));
        assertFalse(encoded.contains("<script>"));
        assertEquals(value, decode(format, encoded));
    }

    @Test
    public void htmlDecodesEntities() {
        HTMLEncodedFormat format = new HTMLEncodedFormat();

        assertEquals("<b>café😀&</b>",
                decode(format, "&lt;b&gt;caf&eacute;&#x1F600;&amp;&lt;/b&gt;"));
    }

    @Test
    public void nullValuesAreSkipped() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new JsonFormat().to(Writable.simple(output), null);

        assertEquals(0, output.size());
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
