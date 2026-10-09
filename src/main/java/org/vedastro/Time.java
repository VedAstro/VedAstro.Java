package org.vedastro;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A moment in time at a location, in the format the VedAstro API expects:
 * {@code "HH:MM DD/MM/YYYY +HH:MM"}.
 *
 * <p>The offset is mandatory and must be a fixed UTC offset such as {@code +05:30} or
 * {@code -05:00}. Timezone names like {@code IST} are not accepted, because a chart must not
 * depend on the server's timezone database.
 *
 * <p>Both components are validated on construction, so an invalid time fails at the call site
 * with a clear message rather than as a confusing API error.
 *
 * <pre>{@code
 * // From an explicit string (validated immediately)
 * Time birth = Time.of("14:30 25/10/1992 +05:30", GeoLocation.of("Mumbai", 72.8777, 19.0760));
 *
 * // From java.time, keeping the ZonedDateTime's own offset
 * Time now = Time.from(ZonedDateTime.now(), location);
 * }</pre>
 *
 * @param stdTime   the API time string
 * @param location  the geographic location of the observer
 */
public record Time(String stdTime, GeoLocation location) implements JsonSerializable {

    /** The API's time layout, using a numeric offset: {@code 14:30 25/10/1992 +05:30}. */
    public static final String WIRE_FORMAT = "HH:MM DD/MM/YYYY +HH:MM";

    private static final Pattern TIME_PATTERN =
            Pattern.compile("^(\\d{2}):(\\d{2}) (\\d{2})/(\\d{2})/(\\d{4}) ([+-]\\d{2}:\\d{2})$");

    public Time {
        if (location == null) {
            throw new IllegalArgumentException("vedastro: a location is required");
        }
        requireApiFormat(stdTime);
    }

    /**
     * Creates a time from an API time string.
     *
     * @param stdTime  for example {@code "14:30 25/10/1992 +05:30"}
     * @param location the observer's location
     * @throws IllegalArgumentException if the string is not a valid API time
     */
    public static Time of(String stdTime, GeoLocation location) {
        return new Time(stdTime, location);
    }

    /**
     * Creates a time from separate calendar fields, zero-padding each part to the API layout.
     *
     * @param hour   0-23
     * @param minute 0-59
     * @param day    day of month
     * @param month  1-12
     * @param year   four-digit year
     * @param offset a fixed UTC offset such as {@code "+05:30"}
     */
    public static Time of(int hour, int minute, int day, int month, int year, String offset,
                          GeoLocation location) {
        String rendered = String.format("%02d:%02d %02d/%02d/%04d %s",
                hour, minute, day, month, year, offset);
        return new Time(rendered, location);
    }

    /**
     * Creates a time from a {@link java.time.ZonedDateTime} or
     * {@link java.time.OffsetDateTime}, preserving its own calendar fields and UTC offset.
     *
     * <p>Pass a value already in the target zone - for example
     * {@code ZonedDateTime.now(ZoneId.of("Asia/Kolkata"))} - rather than relabelling a local
     * time, otherwise the calculated chart will be offset.
     */
    public static Time from(java.time.ZonedDateTime moment, GeoLocation location) {
        return fromOffsetDateTime(moment.toOffsetDateTime(), location);
    }

    /** Creates a time from an {@link java.time.OffsetDateTime}, preserving its offset. */
    public static Time from(java.time.OffsetDateTime moment, GeoLocation location) {
        return fromOffsetDateTime(moment, location);
    }

    private static Time fromOffsetDateTime(java.time.OffsetDateTime moment, GeoLocation location) {
        String offset = moment.getOffset().getId().equals("Z") ? "+00:00" : moment.getOffset().getId();
        return new Time(String.format("%02d:%02d %02d/%02d/%04d %s",
                moment.getHour(), moment.getMinute(), moment.getDayOfMonth(),
                moment.getMonthValue(), moment.getYear(), offset), location);
    }

    /** Creates a time from a {@link java.time.Instant}, rendered in the given zone. */
    public static Time from(java.time.Instant moment, java.time.ZoneId zone, GeoLocation location) {
        return from(moment.atZone(zone), location);
    }

    /** Serializes to the {@code StdTime} and {@code Location} wire fields. */
    @Override
    public Map<String, Object> toJson() {
        var json = new LinkedHashMap<String, Object>();
        json.put("StdTime", stdTime);
        json.put("Location", location.toJson());
        return json;
    }

    @Override
    public String toString() {
        return stdTime + " at " + location;
    }

    /** Validates the full API layout, rejecting impossible dates and offsets. */
    private static void requireApiFormat(String value) {
        if (value == null) {
            throw new IllegalArgumentException("vedastro: time must use " + WIRE_FORMAT);
        }
        var matcher = TIME_PATTERN.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "vedastro: time must use " + WIRE_FORMAT + " (24-hour clock, DD/MM/YYYY order), got '" + value + "'");
        }
        try {
            LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
            LocalDate.of(Integer.parseInt(matcher.group(5)), Integer.parseInt(matcher.group(4)),
                    Integer.parseInt(matcher.group(3)));
            ZoneOffset.of(matcher.group(6));
        } catch (NumberFormatException | DateTimeException failure) {
            throw new IllegalArgumentException(
                    "vedastro: time must use " + WIRE_FORMAT + ", got '" + value + "': " + failure.getMessage());
        }
    }
}
