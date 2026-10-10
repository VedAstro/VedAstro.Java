package org.vedastro;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.vedastro.calculate.Ayanamsa;
import org.vedastro.calculate.Calculators;

/**
 * The VedAstro API client.
 *
 * <p>One instance owns its configuration, holds a connection pool, and is safe to share across
 * every thread in a server. Create it once at start-up and reuse it:
 *
 * <pre>{@code
 * VedAstroClient client = VedAstroClient.builder()
 *         .apiKey(System.getenv("VEDASTRO_API_KEY"))   // omit or leave blank for the free tier
 *         .defaultAyanamsa(Ayanamsa.LAHIRI)
 *         .build();
 *
 * Time birth = Time.of("14:30 25/10/1992 +05:30", GeoLocation.of("Mumbai", 72.8777, 19.0760));
 * Object result = client.calculate().planetRasiD1Sign(PlanetName.SUN, birth);
 * }</pre>
 *
 * <p>No request deadline is applied unless {@link Builder#timeout} sets one: a calculation can take
 * milliseconds or minutes, so the caller decides what is acceptable.
 *
 * <ul>
 *   <li>Every calculator blocks the calling thread. On a server, give each request its own
 *       thread (or virtual thread) instead of serialising calls behind one lock.</li>
 *   <li>An empty API key uses the service's free tier. Never embed a paid key in distributed
 *       artifacts; read it from the environment.</li>
 *   <li>Failures throw {@link ApiException} (remote or malformed response) or
 *       {@link VedAstroException} (transport). Neither message contains the API key.</li>
 *   <li>The SDK never retries and never throttles; see the README for free-tier pacing.</li>
 * </ul>
 */
public final class VedAstroClient {

    /** The public calculator service. */
    public static final String DEFAULT_BASE_URL = "https://vedastro.zaishi.net/api/Calculate";

    /** Prints the familiar one-line banner once per JVM, matching the other SDKs. */
    private static final java.util.concurrent.atomic.AtomicBoolean BANNER_PRINTED =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    private final String apiKey;
    private final String baseUrl;
    private final Duration timeout;
    private final Transport transport;
    private final Ayanamsa defaultAyanamsa;
    private final Calculators calculators;
    private final ThreadLocal<Ayanamsa> scopedAyanamsa = new ThreadLocal<>();

    private VedAstroClient(Builder builder) {
        this.apiKey = builder.apiKey == null ? "" : builder.apiKey.trim();
        this.baseUrl = stripTrailingSlash(builder.baseUrl);
        this.timeout = builder.timeout;
        this.defaultAyanamsa = builder.defaultAyanamsa;
        // No deadline by default: see Builder#timeout. The cast disambiguates the Duration and
        // HttpClient overloads of the HttpTransport constructor.
        this.transport = builder.transport != null ? builder.transport
                : new HttpTransport((Duration) null, builder.timeout);
        this.calculators = new Calculators(this);
        if (!builder.silent && BANNER_PRINTED.compareAndSet(false, true)) {
            System.out.println("VedAstro : Easy To Use Advanced Astrology API");
        }
    }

    /** Starts building a client. */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates a client with the given key and every other setting at its default.
     *
     * @param apiKey your key, or {@code null}/blank for the free tier
     */
    public static VedAstroClient of(String apiKey) {
        return builder().apiKey(apiKey).build();
    }

    /**
     * Creates a client from the {@code VEDASTRO_API_KEY} environment variable, falling back to
     * the free tier when it is unset.
     */
    public static VedAstroClient fromEnvironment() {
        return builder().apiKey(System.getenv("VEDASTRO_API_KEY")).build();
    }

    /** The {@value #VERSION} release. */
    public static final String VERSION = "1.0.0";

    /** The 684 VedAstro calculators. */
    public Calculators calculate() {
        return calculators;
    }

    /** The configured base URL. */
    public String baseUrl() {
        return baseUrl;
    }

    /** The default ayanamsa, or {@code null} when the server chooses. */
    public Ayanamsa defaultAyanamsa() {
        return defaultAyanamsa;
    }

    /** Returns whether a non-blank API key is configured. */
    public boolean hasApiKey() {
        return !apiKey.isEmpty();
    }

    /**
     * Runs the given action with a temporary ayanamsa for <em>this thread only</em>, restoring
     * the previous setting afterwards. Because the value is thread-scoped, two server threads
     * can use different ayanamsas at the same time without interfering.
     *
     * <pre>{@code
     * Object degrees = client.withAyanamsa(Ayanamsa.RAMAN, () -> client.calculate().ayanamsaDegree(birth));
     * }</pre>
     */
    public <T> T withAyanamsa(Ayanamsa ayanamsa, java.util.function.Supplier<T> action) {
        Ayanamsa previous = scopedAyanamsa.get();
        scopedAyanamsa.set(ayanamsa);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                scopedAyanamsa.remove();
            } else {
                scopedAyanamsa.set(previous);
            }
        }
    }

    /**
     * Calls a calculator by its API name. Useful for exploring the API, for calling an endpoint
     * added on the server before the SDK is regenerated, and for generic tooling. Prefer the
     * typed methods on {@link #calculate()}.
     *
     * @param endpoint   the API calculator name, for example {@code "PlanetRasiD1Sign"}
     * @param parameters request parameters; {@link Time}, {@link GeoLocation} and enum values
     *                   are encoded automatically
     * @return the unwrapped payload
     */
    public Object call(String endpoint, Map<String, Object> parameters) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("vedastro: an endpoint name is required");
        }
        var body = new LinkedHashMap<String, Object>(parameters == null ? Map.of() : parameters);
        if (!apiKey.isEmpty()) {
            body.put("APIKey", apiKey);
        }
        Ayanamsa ayanamsa = scopedAyanamsa.get() != null ? scopedAyanamsa.get() : defaultAyanamsa;
        if (ayanamsa != null) {
            body.put("Ayanamsa", ayanamsa.wireValue());
        }
        String request = Json.encode(body);
        Transport.Response response;
        try {
            response = transport.post(baseUrl + "/" + endpoint, request);
        } catch (InterruptedException interrupted) {
            // Restore the interrupt flag so callers up the stack can observe cancellation.
            Thread.currentThread().interrupt();
            throw new VedAstroException("vedastro: request to " + endpoint + " was interrupted", interrupted);
        }
        return decode(endpoint, response);
    }

    private Object decode(String endpoint, Transport.Response response) {
        String text = response.body() == null ? "" : response.body();
        int status = response.statusCode();
        String contentType = response.contentType() == null ? "" : response.contentType();

        if (status < 200 || status >= 300) {
            throw failure(endpoint, status, text.isBlank() ? "API HTTP request failed" : snippet(text));
        }
        // Chart endpoints answer with SVG markup rather than a JSON envelope.
        if (contentType.contains("image/svg+xml") || (!text.isBlank() && text.stripLeading().startsWith("<svg"))) {
            return text;
        }
        Object decoded;
        try {
            decoded = Json.decode(text);
        } catch (IllegalArgumentException malformed) {
            throw failure(endpoint, status, "API returned invalid JSON: " + malformed.getMessage());
        }
        Map<String, Object> envelope = Json.asMap(decoded);
        if ("Fail".equalsIgnoreCase(Json.asString(envelope.get("Status"), ""))) {
            String message = envelope.get("Payload") instanceof String payload ? payload : "API reported failure";
            throw failure(endpoint, status, message);
        }
        if (!envelope.containsKey("Payload") || envelope.get("Payload") == null) {
            throw failure(endpoint, status, "API response is missing its Payload");
        }
        Object payload = envelope.get("Payload");
        // Match the other SDKs: a single-property object is unwrapped to that property.
        if (payload instanceof Map<?, ?> object && object.size() == 1) {
            return object.values().iterator().next();
        }
        return payload;
    }

    /** Builds an exception whose message and cause never echo the API key. */
    private ApiException failure(String endpoint, int status, String message) {
        return new ApiException(endpoint, status, redact(message));
    }

    private String redact(String message) {
        if (apiKey.isEmpty() || message == null) {
            return message;
        }
        return message.replace(apiKey, "[redacted]");
    }

    private static String snippet(String text) {
        String collapsed = text.strip();
        return collapsed.length() <= 500 ? collapsed : collapsed.substring(0, 500) + "...";
    }

    private static String stripTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_BASE_URL;
        }
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    /** Collects client settings. Every field has a sensible default. */
    public static final class Builder {
        private String apiKey = "";
        private String baseUrl = DEFAULT_BASE_URL;
        private Duration timeout;
        private Transport transport;
        private Ayanamsa defaultAyanamsa;
        private boolean silent;

        private Builder() {
        }

        /**
         * Sets your API key. Leave unset or blank to use the free tier (five requests per
         * minute). Read paid keys from the environment, never from source.
         */
        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        /** Points the client at a different Calculate service, for example a staging server. */
        public Builder baseUrl(String baseUrl) {
            if (baseUrl == null || baseUrl.isBlank()) {
                throw new IllegalArgumentException("vedastro: base URL cannot be blank");
            }
            this.baseUrl = baseUrl;
            return this;
        }

        /**
         * Sets a deadline for the whole request, including reading the response body.
         *
         * <p><strong>No deadline is applied by default</strong>, and that is deliberate: a
         * VedAstro calculation can take milliseconds or minutes, and this library cannot know
         * what is acceptable for your workload. A built-in deadline would be brittle logic that
         * can truncate a valid answer. Set one only when your own code has decided a request has
         * run too long - for example because a web request or a job has its own budget.
         */
        public Builder timeout(Duration timeout) {
            if (timeout == null || timeout.isZero() || timeout.isNegative()) {
                throw new IllegalArgumentException("vedastro: timeout must be positive");
            }
            this.timeout = timeout;
            return this;
        }

        /** Convenience for {@link #timeout(Duration)}. */
        public Builder timeout(java.time.temporal.TemporalAmount amount) {
            return timeout(Duration.from(amount));
        }

        /** Sets the ayanamsa sent with every request from this client. */
        public Builder defaultAyanamsa(Ayanamsa ayanamsa) {
            this.defaultAyanamsa = ayanamsa;
            return this;
        }

        /**
         * Supplies a custom {@link Transport}, for example to route through a proxy or to stub
         * the API in tests. Defaults to {@link HttpTransport}.
         */
        public Builder transport(Transport transport) {
            if (transport == null) {
                throw new IllegalArgumentException("vedastro: transport cannot be null");
            }
            this.transport = transport;
            return this;
        }

        /** Suppresses the one-line start-up banner. Handy in tests and CLI tools. */
        public Builder silent(boolean silent) {
            this.silent = silent;
            return this;
        }

        public VedAstroClient build() {
            return new VedAstroClient(this);
        }
    }
}
