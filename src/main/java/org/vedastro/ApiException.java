package org.vedastro;

/**
 * Raised when the API reports a failure, returns a non-success HTTP status, or sends a
 * response the SDK cannot decode.
 *
 * <p>The API key is never included in {@link #getMessage()}: any occurrence of the configured
 * key is replaced with {@code [redacted]} so a credential cannot leak into logs.
 */
public class ApiException extends VedAstroException {

    private static final long serialVersionUID = 1L;

    private final String endpoint;
    private final int statusCode;

    public ApiException(String endpoint, int statusCode, String message) {
        super("vedastro: " + endpoint + " (HTTP " + statusCode + "): " + message);
        this.endpoint = endpoint;
        this.statusCode = statusCode;
    }

    /** The calculator endpoint that failed, for example {@code PlanetRasiD1Sign}. */
    public String getEndpoint() {
        return endpoint;
    }

    /** The HTTP status code, or {@code 0} when no response was received. */
    public int getStatusCode() {
        return statusCode;
    }
}
