package org.vedastro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Time and location are validated eagerly, so a mistyped chart fails at the call site instead
 * of arriving as a confusing API error. These tests pin that behaviour down.
 */
class TimeTest {

    private static final GeoLocation MUMBAI = new GeoLocation("Mumbai", 72.8777, 19.0760);

    @Test
    @DisplayName("accepts the API time layout")
    void acceptsValidTimes() {
        assertEquals("14:30 25/10/1992 +05:30", Time.of("14:30 25/10/1992 +05:30", MUMBAI).stdTime());
        assertEquals("00:00 01/01/2000 -05:00", Time.of("00:00 01/01/2000 -05:00", MUMBAI).stdTime());
        assertEquals("23:45 15/08/1985 +09:00", Time.of("23:45 15/08/1985 +09:00", MUMBAI).stdTime());
        assertEquals("06:30 25/10/1992 +00:00", Time.of("06:30 25/10/1992 +00:00", MUMBAI).stdTime());
    }

    @Test
    @DisplayName("rejects the mistakes beginners actually make")
    void rejectsCommonMistakes() {
        // AM/PM is not supported.
        assertThrows(IllegalArgumentException.class, () -> Time.of("2:30 PM 25/10/1992 +05:30", MUMBAI));
        // ISO date order.
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 1992-10-25 +05:30", MUMBAI));
        // Missing offset.
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 25/10/1992", MUMBAI));
        // Named zone instead of a numeric offset.
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 25/10/1992 IST", MUMBAI));
        // Single-digit hour.
        assertThrows(IllegalArgumentException.class, () -> Time.of("4:30 25/10/1992 +05:30", MUMBAI));
        // Impossible calendar values.
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 31/02/1992 +05:30", MUMBAI));
        assertThrows(IllegalArgumentException.class, () -> Time.of("25:00 25/10/1992 +05:30", MUMBAI));
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 25/13/1992 +05:30", MUMBAI));
        // Out-of-range offset.
        assertThrows(IllegalArgumentException.class, () -> Time.of("14:30 25/10/1992 +19:00", MUMBAI));
        // Null time, missing location.
        assertThrows(IllegalArgumentException.class, () -> new Time(null, MUMBAI));
        assertThrows(IllegalArgumentException.class, () -> new Time("14:30 25/10/1992 +05:30", null));
    }

    @Test
    @DisplayName("builds the same string from explicit fields")
    void buildsFromFields() {
        var fromFields = Time.of(14, 30, 25, 10, 1992, "+05:30", MUMBAI);
        assertEquals("14:30 25/10/1992 +05:30", fromFields.stdTime());
        assertEquals(Time.of("14:30 25/10/1992 +05:30", MUMBAI), fromFields);
    }

    @Test
    @DisplayName("preserves the offset of a ZonedDateTime")
    void buildsFromZonedDateTime() {
        var moment = ZonedDateTime.of(1992, 10, 25, 14, 30, 0, 0, ZoneId.of("Asia/Kolkata"));
        assertEquals("14:30 25/10/1992 +05:30", Time.from(moment, MUMBAI).stdTime());

        var newYork = ZonedDateTime.of(1997, 6, 15, 14, 30, 0, 0, ZoneId.of("America/New_York"));
        assertEquals("14:30 15/06/1997 -04:00", Time.from(newYork, MUMBAI).stdTime());
    }

    @Test
    @DisplayName("renders an offset of Z as +00:00")
    void rendersUtcOffset() {
        var utc = OffsetDateTime.of(1992, 10, 25, 14, 30, 0, 0, ZoneOffset.UTC);
        assertEquals("14:30 25/10/1992 +00:00", Time.from(utc, MUMBAI).stdTime());
        // An instant resolved in UTC goes down the same path.
        assertEquals("14:30 25/10/1992 +00:00",
                Time.from(Instant.parse("1992-10-25T14:30:00Z"), ZoneOffset.UTC, MUMBAI).stdTime());
    }

    @Test
    @DisplayName("converts an Instant through a zone")
    void buildsFromInstant() {
        var instant = Instant.parse("1992-10-25T09:00:00Z");
        assertEquals("14:30 25/10/1992 +05:30", Time.from(instant, ZoneId.of("Asia/Kolkata"), MUMBAI).stdTime());
    }

    @Test
    @DisplayName("validates location bounds and name")
    void validatesLocations() {
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation("", 72.0, 19.0));
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation(null, 72.0, 19.0));
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation("X", 181.0, 19.0));
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation("X", 72.0, 91.0));
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation("X", Double.NaN, 19.0));
        assertThrows(IllegalArgumentException.class, () -> new GeoLocation("X", 72.0, Double.POSITIVE_INFINITY));
        // The boundary values themselves are legal.
        assertEquals(180.0, new GeoLocation("X", 180.0, 90.0).longitude());
        assertEquals(-90.0, new GeoLocation("X", -180.0, -90.0).latitude());
    }
}
