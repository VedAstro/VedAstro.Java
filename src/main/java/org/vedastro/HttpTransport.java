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
 */
public final class HttpTransport implements Transport {

    /** The JDK client is safe for concurrent use; one instance serves every request. */
    private final HttpClient httpClient;
    private final Duration requestTimeout;

    public HttpTransport(Duration connectTimeout, Duration requestTimeout) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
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

    @Override
    public Response post(String url, String body) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, image/svg+xml")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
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
