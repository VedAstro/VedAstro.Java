package org.vedastro;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * The default {@link Transport}, built on the JDK's {@link HttpClient}.
 *
 * <p>No third-party HTTP library is required. The underlying client pools connections, so
 * create one transport per {@link VedAstroClient} and reuse it - do not build a new one per
 * request.
 *
 * <p><strong>No deadline is applied unless you supply one.</strong> A VedAstro calculation can
 * take milliseconds or minutes, and a client library cannot know what is acceptable for the
 * caller's workload, so imposing a default would be brittle logic that can truncate a valid
 * answer. Pass a timeout only when your own code has decided a request has run too long.
 */
public final class HttpTransport implements Transport {

    /** The JDK client is safe for concurrent use; one instance serves every request. */
    private final HttpClient httpClient;
    private final Duration requestTimeout;

    /**
     * Builds a transport with no connection or request deadline.
     *
     * <p>Both are left to the operating system and to {@link HttpClient}'s own defaults, so a
     * slow but healthy connection is never cut short.
     */
    public HttpTransport() {
        // Casts disambiguate the overloads: a bare null matches both Duration and HttpClient.
        this((Duration) null, (Duration) null);
    }

    /**
     * @param connectTimeout Deadlines for establishing the connection, or {@code null} for none.
     * @param requestTimeout Deadline for the whole request, or {@code null} for none.
     */
    public HttpTransport(Duration connectTimeout, Duration requestTimeout) {
        var builder = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL);
        if (connectTimeout != null) {
            builder.connectTimeout(connectTimeout);
        }
        this.httpClient = builder.build();
        this.requestTimeout = requestTimeout;
    }

    /** Builds a transport that reuses an existing {@link HttpClient}, for example a tuned one. */
    public HttpTransport(HttpClient httpClient, Duration requestTimeout) {
        if (httpClient == null) {
            throw new IllegalArgumentException("vedastro: HTTP client cannot be null");
        }
        this.httpClient = httpClient;
        this.requestTimeout = requestTimeout;
    }

    /** The request deadline in use, or {@code null} when the transport applies none. */
    public Duration requestTimeout() {
        return requestTimeout;
    }

    @Override
    public Response post(String url, String body) throws InterruptedException {
        var builder = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, image/svg+xml")
                .POST(HttpRequest.BodyPublishers.ofString(body));

        if (requestTimeout != null) {
            builder.timeout(requestTimeout);
        }

        HttpRequest request = builder.build();
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException failure) {
            // The cause is included because "connection refused" and "unknown host" need
            // different fixes; the message never contains credentials.
            throw new VedAstroException("vedastro: HTTP request to " + url + " failed (" + failure.getMessage() + ")",
                    failure);
        }
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        return new Response(response.statusCode(), response.body(), contentType);
    }
}
