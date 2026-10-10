package org.vedastro.demos;

import java.time.Duration;
import java.util.Map;
import org.vedastro.ApiException;
import org.vedastro.GeoLocation;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.VedAstroException;
import org.vedastro.calculate.PlanetName;

/**
 * DEMO: Error handling and configuration.
 *
 * <p>USE CASE: build a production-ready client and handle every failure mode
 * <p>DIFFICULTY: Intermediate
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.ErrorHandling}
 */
public final class ErrorHandling {

    private ErrorHandling() {
    }

    public static void main(String[] args) {
        // A configured client: an explicit default ayanamsa, and the key read from the environment
        // rather than hard-coded. No timeout is set, because the library applies none by default -
        // a calculation can legitimately take minutes, so only the caller can judge a deadline.
        // If your request or job has its own budget, add .timeout(Duration.ofSeconds(...)).
        VedAstroClient client = VedAstroClient.builder()
                .apiKey(System.getenv().getOrDefault("VEDASTRO_API_KEY", "FreeAPIUser"))
                .defaultAyanamsa(org.vedastro.calculate.Ayanamsa.LAHIRI)
                .build();

        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        // 1. Client-side validation fails fast, before any network call.
        try {
            Time.of("2:30 PM 25/10/1992 +05:30", GeoLocation.of("Mumbai", 72.8777, 19.0760));
        } catch (IllegalArgumentException invalid) {
            System.out.println("[validation] " + invalid.getMessage());
        }

        // 2. A normal call, guarded as a server would guard it.
        try {
            Object result = client.calculate().planetRasiD1Sign(PlanetName.SUN, birth);
            System.out.println("[ok] Sun in " + DemoSupport.field(result, "Name"));
        } catch (ApiException remote) {
            // The API answered, but reported a failure: bad key, rate limit, bad input.
            System.out.println("[api] " + remote.getEndpoint() + " HTTP " + remote.getStatusCode()
                    + ": " + remote.getMessage());
        } catch (VedAstroException transport) {
            // The request never produced a usable response: DNS, TLS, timeout, connection reset.
            System.out.println("[transport] " + transport.getMessage());
        }

        // 3. Calling an endpoint that does not exist shows the ApiException path.
        try {
            client.call("ThisEndpointDoesNotExist", Map.of("time", birth));
        } catch (ApiException missing) {
            System.out.println("[api] " + missing.getEndpoint() + " -> HTTP " + missing.getStatusCode());
        }

        // 4. A small helper that retries a transient failure. The SDK never retries on its own,
        //    because only the caller knows whether a second request is safe.
        Object sign = withRetry(() -> client.calculate().planetRasiD1Sign(PlanetName.MOON, birth), 3);
        System.out.println("[retry ok] Moon in " + DemoSupport.field(sign, "Name"));
    }

    /** Runs an action, retrying transient failures with a fixed delay. */
    private static Object withRetry(java.util.function.Supplier<Object> action, int attempts) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (VedAstroException failure) {
                if (attempt >= attempts) {
                    throw failure;
                }
                System.out.println("   retry " + attempt + "/" + (attempts - 1) + ": " + failure.getMessage());
                try {
                    Thread.sleep(DemoSupport.freeTier() ? 13_000L : 1_000L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new VedAstroException("interrupted while retrying", interrupted);
                }
            }
        }
    }
}
