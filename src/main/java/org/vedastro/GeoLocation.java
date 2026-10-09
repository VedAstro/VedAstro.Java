package org.vedastro;

/**
 * A geographic location, in degrees.
 *
 * <p>Coordinates are validated here, the moment the object is created, so a mistyped or
 * swapped pair fails immediately instead of producing a plausible but wrong chart.
 *
 * <p>Longitude comes first, matching the Python, Node.js and Go SDKs.
 *
 * @param name      a human-readable place name, for example {@code "Mumbai"}
 * @param longitude degrees east of Greenwich, from -180 to 180
 * @param latitude  degrees north of the equator, from -90 to 90
 */
public record GeoLocation(String name, double longitude, double latitude) implements JsonSerializable {

    public GeoLocation {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("vedastro: a location name is required");
        }
        if (Double.isNaN(longitude) || Double.isInfinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("vedastro: longitude must be between -180 and 180, got " + longitude);
        }
        if (Double.isNaN(latitude) || Double.isInfinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("vedastro: latitude must be between -90 and 90, got " + latitude);
        }
    }

    /** Convenience factory mirroring the other SDKs' constructor name. */
    public static GeoLocation of(String name, double longitude, double latitude) {
        return new GeoLocation(name, longitude, latitude);
    }

    /** Serializes to the {@code Name}, {@code Longitude}, {@code Latitude} wire fields. */
    @Override
    public java.util.Map<String, Object> toJson() {
        var json = new java.util.LinkedHashMap<String, Object>();
        json.put("Name", name);
        json.put("Longitude", longitude);
        json.put("Latitude", latitude);
        return json;
    }

    @Override
    public String toString() {
        return name + " (" + longitude + ", " + latitude + ")";
    }
}
