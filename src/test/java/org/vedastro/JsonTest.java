package org.vedastro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.vedastro.calculate.PlanetName;

/**
 * The SDK ships its own JSON codec to stay dependency-free, so it is covered directly here:
 * numbers must stay valid JSON, escapes must round-trip, and malformed input must fail loudly.
 */
class JsonTest {

    @Test
    @DisplayName("encodes the primitive types")
    void encodesPrimitives() {
        assertEquals("null", Json.encode(null));
        assertEquals("\"text\"", Json.encode("text"));
        assertEquals("true", Json.encode(true));
        assertEquals("false", Json.encode(false));
        assertEquals("42", Json.encode(42));
        assertEquals("-7", Json.encode(-7L));
        assertEquals("1.5", Json.encode(1.5));
    }

    @Test
    @DisplayName("writes whole doubles without an exponent, so output stays valid JSON")
    void writesWholeDoublesPlainly() {
        // Double.toString would produce "1.0E10", which is not valid JSON.
        assertEquals("10000000000", Json.encode(1.0E10));
        assertEquals("2", Json.encode(2.0));
        assertEquals("0.7244099601949698", Json.encode(0.7244099601949698));
    }

    @Test
    @DisplayName("escapes control characters and quotes")
    void escapesStrings() {
        assertEquals("\"a\\\"b\"", Json.encode("a\"b"));
        assertEquals("\"line\\nbreak\"", Json.encode("line\nbreak"));
        assertEquals("\"tab\\there\"", Json.encode("tab\there"));
        assertEquals("\"back\\\\slash\"", Json.encode("back\\slash"));
        assertEquals("\"\\u0001\"", Json.encode("\u0001"));
    }

    @Test
    @DisplayName("encodes enums through their wireValue method")
    void encodesEnumsByWireValue() {
        assertEquals("\"LAHIRI\"", Json.encode(org.vedastro.calculate.Ayanamsa.LAHIRI));
        assertEquals("\"FAGAN_BRADLEY\"", Json.encode(org.vedastro.calculate.Ayanamsa.FAGAN_BRADLEY));
    }

    @Test
    @DisplayName("encodes PlanetName as a JSON string, not an object")
    void encodesPlanetName() {
        assertEquals("\"Sun\"", Json.encode(PlanetName.SUN));
        assertEquals("\"All\"", Json.encode(PlanetName.ALL));
    }

    @Test
    @DisplayName("encodes Time and GeoLocation with the API's field names")
    void encodesTimeAndLocation() {
        var location = new GeoLocation("Mumbai", 72.8777, 19.0760);
        assertEquals("{\"Name\":\"Mumbai\",\"Longitude\":72.8777,\"Latitude\":19.076}",
                Json.encode(location));

        var time = Time.of("14:30 25/10/1992 +05:30", location);
        assertEquals("{\"StdTime\":\"14:30 25/10/1992 +05:30\","
                        + "\"Location\":{\"Name\":\"Mumbai\",\"Longitude\":72.8777,\"Latitude\":19.076}}",
                Json.encode(time));
    }

    @Test
    @DisplayName("encodes lists and nested maps")
    void encodesCollections() {
        assertEquals("[\"Sun\",\"Moon\"]", Json.encode(List.of(PlanetName.SUN, PlanetName.MOON)));

        var nested = new LinkedHashMap<String, Object>();
        nested.put("planets", List.of(PlanetName.SUN));
        nested.put("levels", 3);
        nested.put("flag", false);
        assertEquals("{\"planets\":[\"Sun\"],\"levels\":3,\"flag\":false}", Json.encode(nested));
    }

    @Test
    @DisplayName("decodes objects, arrays, and scalars")
    void decodesJson() {
        var decoded = Json.decode("""
                {"Status":"Success","Payload":{"Name":"Libra","DegreesIn":{"TotalDegrees":"8.44"}},"List":[1,2,3],"Empty":null}
                """);
        var map = Json.asMap(decoded);
        assertEquals("Success", map.get("Status"));
        assertEquals("Libra", Json.asMap(map.get("Payload")).get("Name"));
        assertEquals(3, Json.asList(map.get("List")).size());
        assertTrue(map.containsKey("Empty"));
        assertNull(map.get("Empty"));
    }

    @Test
    @DisplayName("decodes every JSON number as a Double, matching the other SDKs")
    void decodesNumbersAsDouble() {
        assertInstanceOf(Double.class, Json.decode("42"));
        assertEquals(42.0, Json.decode("42"));
        assertEquals(-1.5, Json.decode("-1.5"));
        assertEquals(1.0E10, Json.decode("1e10"));
        // Whole numbers are still readable as ints when the caller wants one.
        assertEquals(42, Json.asInt(Json.decode("42"), -1));
        assertEquals(-1, Json.asInt("not a number", -1));
    }

    @Test
    @DisplayName("round-trips unicode and escaped text")
    void roundTripsText() {
        var original = "Saturn ° 7th \"house\"\n\ttab";
        var encoded = Json.encode(Map.of("text", original));
        var decoded = Json.asMap(Json.decode(encoded)).get("text");
        assertEquals(original, decoded);
    }

    @Test
    @DisplayName("rejects malformed JSON instead of guessing")
    void rejectsMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> Json.decode(""));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("{"));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("{\"a\":}"));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("[1,2"));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("{\"a\":1} trailing"));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("nope"));
        assertThrows(IllegalArgumentException.class, () -> Json.decode("{\"a\":\"unterminated}"));
    }

    @Test
    @DisplayName("refuses to encode non-finite numbers")
    void rejectsNonFiniteNumbers() {
        assertThrows(IllegalArgumentException.class, () -> Json.encode(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Json.encode(Double.POSITIVE_INFINITY));
    }

    @Test
    @DisplayName("asMap and asList are tolerant of unexpected shapes")
    void tolerantAccessors() {
        assertTrue(Json.asMap("not a map").isEmpty());
        assertTrue(Json.asList("not a list").isEmpty());
        assertFalse(Json.asMap(Json.decode("{}")).containsKey("missing"));
    }
}
