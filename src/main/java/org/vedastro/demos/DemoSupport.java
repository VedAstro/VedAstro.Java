package org.vedastro.demos;

import org.vedastro.VedAstroClient;

/**
 * Shared helpers for the demos.
 *
 * <p>Created for the sample programs in this package; application code does not need it. The
 * important part is {@link #client()}, which shows the recommended way to build one client and
 * reuse it.
 */
final class DemoSupport {

    /** The free-tier pacing delay. Five requests per minute means one every twelve seconds. */
    private static final long FREE_TIER_GAP_MILLIS = 13_000L;

    private DemoSupport() {
    }

    /**
     * Builds one client for the whole program. A client holds a connection pool and is safe to
     * share, so create it once rather than per call.
     */
    static VedAstroClient client() {
        String key = System.getenv("VEDASTRO_API_KEY");
        boolean freeTier = key == null || key.isBlank();
        var builder = VedAstroClient.builder()
                .apiKey(freeTier ? "FreeAPIUser" : key)
                .silent(true);
        return builder.build();
    }

    /** Returns whether the client is on the free tier, which needs pacing. */
    static boolean freeTier() {
        String key = System.getenv("VEDASTRO_API_KEY");
        return key == null || key.isBlank();
    }

    /** Waits between calls so the free tier's rate limit is never reached. */
    static void pace() throws InterruptedException {
        if (freeTier()) {
            Thread.sleep(FREE_TIER_GAP_MILLIS);
        }
    }

    /** Reads a field from an object payload, or returns {@code "(missing)"}. */
    static String field(Object payload, String key) {
        Object value = org.vedastro.Json.asMap(payload).get(key);
        return value == null ? "(missing)" : String.valueOf(value);
    }
}
