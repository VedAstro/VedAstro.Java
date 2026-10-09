package org.vedastro;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A small, dependency-free JSON codec.
 *
 * <p>The SDK deliberately ships no runtime dependencies, so this class implements only the
 * subset of JSON the VedAstro API needs:
 *
 * <ul>
 *   <li>Decoding produces plain Java values: {@code LinkedHashMap} for objects (insertion
 *       order preserved, so output reads like the API's own JSON), {@code ArrayList} for
 *       arrays, {@code String}, {@code Double}, {@code Boolean}, and {@code null}.</li>
 *   <li>Encoding accepts the same values plus {@link JsonSerializable}, records, enums,
 *       and any object exposing a {@code toJson()} method.</li>
 * </ul>
 *
 * <p>Integral numbers are decoded as {@code Double} so that every JSON number has one Java
 * type, matching the Go SDK where all numbers are {@code float64}. Call {@link #asInt} when a
 * whole number is required.
 *
 * <p>Instances are stateless and safe to share between threads.
 */
public final class Json {

    private Json() {
    }

    // ------------------------------------------------------------------ encoding

    /** Encodes a value as JSON. Returns {@code "null"} for a null input. */
    public static String encode(Object value) {
        var builder = new StringBuilder(256);
        write(builder, value);
        return builder.toString();
    }

    private static void write(StringBuilder output, Object value) {
        switch (value) {
            case null -> output.append("null");
            case String text -> writeString(output, text);
            case Boolean flag -> output.append(flag);
            case Number number -> writeNumber(output, number);
            case Enum<?> constant -> writeString(output, enumWireValue(constant));
            case Map<?, ?> map -> writeObject(output, map);
            case Collection<?> collection -> writeArray(output, collection);
            case Object[] array -> writeArray(output, List.of(array));
            default -> {
                if (value.getClass().isArray()) {
                    writeArray(output, boxArray(value));
                } else if (value instanceof JsonSerializable serializable) {
                    write(output, serializable.toJson());
                } else {
                    var preEncoded = viaAsJson(value);
                    if (preEncoded != null) {
                        output.append(preEncoded);
                        return;
                    }
                    var converted = viaToJson(value);
                    if (converted != null) {
                        write(output, converted);
                    } else if (value.getClass().isRecord()) {
                        writeObject(output, recordToMap(value));
                    } else {
                        throw new IllegalArgumentException(
                                "Cannot encode " + value.getClass().getName() + " as JSON");
                    }
                }
            }
        }
    }

    private static void writeObject(StringBuilder output, Map<?, ?> map) {
        output.append('{');
        var first = true;
        for (var entry : map.entrySet()) {
            if (!first) {
                output.append(',');
            }
            first = false;
            writeString(output, String.valueOf(entry.getKey()));
            output.append(':');
            write(output, entry.getValue());
        }
        output.append('}');
    }

    private static void writeArray(StringBuilder output, Collection<?> values) {
        output.append('[');
        var first = true;
        for (var value : values) {
            if (!first) {
                output.append(',');
            }
            first = false;
            write(output, value);
        }
        output.append(']');
    }

    private static void writeNumber(StringBuilder output, Number number) {
        if (number instanceof Double || number instanceof Float) {
            var value = number.doubleValue();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Cannot encode a non-finite number as JSON");
            }
            if (value == Math.rint(value)) {
                long asLong = (long) value;
                if ((double) asLong == value) {
                    output.append(asLong);
                    return;
                }
            }
            output.append(value);
            return;
        }
        output.append(number);
    }

    private static void writeString(StringBuilder output, String text) {
        output.append('"');
        for (var index = 0; index < text.length(); index++) {
            var character = text.charAt(index);
            switch (character) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                default -> {
                    if (character < 0x20) {
                        output.append(String.format("\\u%04x", (int) character));
                    } else {
                        output.append(character);
                    }
                }
            }
        }
        output.append('"');
    }

    /** Reads the wire value of an enum constant, preferring a {@code wireValue()} method. */
    private static String enumWireValue(Enum<?> constant) {
        try {
            Method accessor = constant.getClass().getMethod("wireValue");
            Object result = accessor.invoke(constant);
            if (result != null) {
                return String.valueOf(result);
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through to the constant name.
        }
        return constant.name();
    }

    /** Invokes a public no-argument {@code asJson()} method, which returns finished JSON. */
    private static String viaAsJson(Object value) {
        try {
            Method method = value.getClass().getMethod("asJson");
            if (method.getParameterCount() == 0 && method.getReturnType() == String.class) {
                return (String) method.invoke(value);
            }
        } catch (ReflectiveOperationException ignored) {
            // No usable asJson method.
        }
        return null;
    }

    /** Invokes a public no-argument {@code toJson()} method if one exists. */
    private static Object viaToJson(Object value) {
        try {
            Method method = value.getClass().getMethod("toJson");
            if (method.getParameterCount() == 0 && Map.class.isAssignableFrom(method.getReturnType())) {
                return method.invoke(value);
            }
        } catch (ReflectiveOperationException ignored) {
            // No usable toJson method.
        }
        return null;
    }

    private static Map<String, Object> recordToMap(Object record) {
        var map = new LinkedHashMap<String, Object>();
        for (RecordComponent component : record.getClass().getRecordComponents()) {
            try {
                map.put(component.getName(), component.getAccessor().invoke(record));
            } catch (ReflectiveOperationException failure) {
                throw new IllegalArgumentException("Cannot read record component " + component.getName(), failure);
            }
        }
        return map;
    }

    private static List<Object> boxArray(Object array) {
        var length = java.lang.reflect.Array.getLength(array);
        var values = new ArrayList<Object>(length);
        for (var index = 0; index < length; index++) {
            values.add(java.lang.reflect.Array.get(array, index));
        }
        return values;
    }

    // ------------------------------------------------------------------ decoding

    /**
     * Decodes a JSON document.
     *
     * @throws IllegalArgumentException if the text is not valid JSON
     */
    public static Object decode(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Cannot decode null JSON");
        }
        var reader = new Reader(text);
        reader.skipWhitespace();
        if (reader.atEnd()) {
            throw new IllegalArgumentException("JSON input is empty");
        }
        Object value = reader.readValue();
        reader.skipWhitespace();
        if (!reader.atEnd()) {
            throw new IllegalArgumentException("Unexpected trailing content at offset " + reader.position);
        }
        return value;
    }

    /** Casts a decoded value to a Map, or returns an empty map when it is not one. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    /** Casts a decoded value to a List, or returns an empty list when it is not one. */
    @SuppressWarnings("unchecked")
    public static List<Object> asList(Object value) {
        return value instanceof List<?> list ? (List<Object>) list : List.of();
    }

    /** Reads a value as an int, accepting the Double produced by JSON decoding. */
    public static int asInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    /** Reads a value as a String, or returns the fallback when it is not one. */
    public static String asString(Object value, String fallback) {
        return value instanceof String text ? text : fallback;
    }

    /** A streaming reader over the JSON text. Not thread-safe; one per decode call. */
    private static final class Reader {
        private final String text;
        private int position;

        Reader(String text) {
            this.text = text;
        }

        boolean atEnd() {
            return position >= text.length();
        }

        void skipWhitespace() {
            while (position < text.length()) {
                char current = text.charAt(position);
                if (current == ' ' || current == '\t' || current == '\n' || current == '\r') {
                    position++;
                } else {
                    break;
                }
            }
        }

        Object readValue() {
            skipWhitespace();
            if (atEnd()) {
                throw fail("Unexpected end of JSON");
            }
            char current = text.charAt(position);
            return switch (current) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            var map = new LinkedHashMap<String, Object>();
            position++; // '{'
            skipWhitespace();
            if (!atEnd() && text.charAt(position) == '}') {
                position++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (atEnd() || text.charAt(position) != '"') {
                    throw fail("Expected a string key in object");
                }
                String key = readString();
                skipWhitespace();
                if (atEnd() || text.charAt(position) != ':') {
                    throw fail("Expected ':' after object key");
                }
                position++;
                map.put(key, readValue());
                skipWhitespace();
                if (atEnd()) {
                    throw fail("Unterminated object");
                }
                char next = text.charAt(position);
                if (next == ',') {
                    position++;
                    continue;
                }
                if (next == '}') {
                    position++;
                    return map;
                }
                throw fail("Expected ',' or '}' in object");
            }
        }

        private List<Object> readArray() {
            var values = new ArrayList<>();
            position++; // '['
            skipWhitespace();
            if (!atEnd() && text.charAt(position) == ']') {
                position++;
                return values;
            }
            while (true) {
                values.add(readValue());
                skipWhitespace();
                if (atEnd()) {
                    throw fail("Unterminated array");
                }
                char next = text.charAt(position);
                if (next == ',') {
                    position++;
                    continue;
                }
                if (next == ']') {
                    position++;
                    return values;
                }
                throw fail("Expected ',' or ']' in array");
            }
        }

        private String readString() {
            position++; // opening quote
            var builder = new StringBuilder();
            while (true) {
                if (atEnd()) {
                    throw fail("Unterminated string");
                }
                char current = text.charAt(position++);
                if (current == '"') {
                    return builder.toString();
                }
                if (current != '\\') {
                    builder.append(current);
                    continue;
                }
                if (atEnd()) {
                    throw fail("Unterminated escape sequence");
                }
                char escaped = text.charAt(position++);
                switch (escaped) {
                    case '"' -> builder.append('"');
                    case '\\' -> builder.append('\\');
                    case '/' -> builder.append('/');
                    case 'b' -> builder.append('\b');
                    case 'f' -> builder.append('\f');
                    case 'n' -> builder.append('\n');
                    case 'r' -> builder.append('\r');
                    case 't' -> builder.append('\t');
                    case 'u' -> {
                        if (position + 4 > text.length()) {
                            throw fail("Truncated unicode escape");
                        }
                        String hex = text.substring(position, position + 4);
                        try {
                            builder.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException failure) {
                            throw fail("Invalid unicode escape \\u" + hex);
                        }
                        position += 4;
                    }
                    default -> throw fail("Invalid escape \\" + escaped);
                }
            }
        }

        private Object readLiteral(String literal, Object value) {
            if (!text.startsWith(literal, position)) {
                throw fail("Invalid literal");
            }
            position += literal.length();
            return value;
        }

        private Double readNumber() {
            int start = position;
            if (!atEnd() && (text.charAt(position) == '-' || text.charAt(position) == '+')) {
                position++;
            }
            while (!atEnd()) {
                char current = text.charAt(position);
                if ((current >= '0' && current <= '9') || current == '.' || current == 'e'
                        || current == 'E' || current == '+' || current == '-') {
                    position++;
                } else {
                    break;
                }
            }
            String slice = text.substring(start, position);
            if (slice.isEmpty()) {
                throw fail("Expected a JSON value");
            }
            try {
                return Double.valueOf(slice);
            } catch (NumberFormatException failure) {
                throw fail("Invalid number '" + slice + "'");
            }
        }

        private IllegalArgumentException fail(String message) {
            return new IllegalArgumentException(message + " at offset " + position);
        }
    }
}
