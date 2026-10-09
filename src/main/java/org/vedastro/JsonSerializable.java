package org.vedastro;

import java.util.Map;

/**
 * Implemented by types that know their own JSON representation.
 *
 * <p>{@link Time} and {@link GeoLocation} use this so request bodies match the Python, Node.js
 * and Go SDKs field for field. You normally do not implement this yourself; any record or
 * object exposing a public no-argument {@code toJson()} method is encoded the same way.
 */
public interface JsonSerializable {

    /** Returns the JSON object that represents this value. */
    Map<String, Object> toJson();
}
