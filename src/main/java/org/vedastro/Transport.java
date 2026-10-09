package org.vedastro;

/**
 * Sends one HTTP request. Implement this to route the SDK through a proxy, a mock server, or
 * a custom stack; otherwise the SDK uses {@link HttpTransport}.
 *
 * <p>Implementations must be safe for concurrent use, because one client is typically shared
 * by many server threads.
 */
public interface Transport {

    /**
     * Performs a blocking POST.
     *
     * @param url     the absolute endpoint URL
     * @param body    the JSON request body
     * @return the response status code and body
     * @throws VedAstroException  if the request cannot be completed
     * @throws InterruptedException if the calling thread is interrupted while waiting
     */
    Response post(String url, String body) throws InterruptedException;

    /** A captured HTTP response. */
    record Response(int statusCode, String body, String contentType) {
    }
}
