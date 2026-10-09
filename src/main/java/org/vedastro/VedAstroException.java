package org.vedastro;

/**
 * Base class for every failure raised by the SDK.
 *
 * <p>All failures are unchecked, so calling code on a server is not forced into {@code try}
 * blocks it cannot act on. Catch {@link ApiException} when you want to react to a specific
 * remote failure, or this type to catch anything the SDK throws.
 */
public class VedAstroException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public VedAstroException(String message) {
        super(message);
    }

    public VedAstroException(String message, Throwable cause) {
        super(message, cause);
    }
}
