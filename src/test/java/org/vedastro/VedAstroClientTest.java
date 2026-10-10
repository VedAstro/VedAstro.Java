package org.vedastro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.vedastro.calculate.Ayanamsa;
import org.vedastro.calculate.Calculators;
import org.vedastro.calculate.PlanetName;

/**
 * Exercises request building and response handling against a fake transport, so the tests are
 * fast, deterministic, and need no network or API key.
 */
class VedAstroClientTest {

    /** Captures every request and replays a canned response. */
    private static final class FakeTransport implements Transport {
        private final List<String> urls = new ArrayList<>();
        private final List<String> bodies = new ArrayList<>();
        private Response response = new Response(200, "{\"Status\":\"Success\",\"Payload\":{}}", "application/json");
        private VedAstroException failure;

        @Override
        public Response post(String url, String body) {
            if (failure != null) {
                throw failure;
            }
            urls.add(url);
            bodies.add(body);
            return response;
        }

        Map<String, Object> lastBody() {
            return Json.asMap(Json.decode(bodies.get(bodies.size() - 1)));
        }
    }

    private static VedAstroClient client(FakeTransport transport) {
        return VedAstroClient.builder()
                .apiKey("test-key")
                .transport(transport)
                .silent(true)
                .build();
    }

    private static Time birth() {
        return Time.of("14:30 25/10/1992 +05:30", new GeoLocation("Mumbai", 72.8777, 19.0760));
    }

    @Test
    @DisplayName("posts to the endpoint with the API key, time, and planet on the wire")
    void buildsTheRequestBody() {
        var transport = new FakeTransport();
        var client = client(transport);

        client.calculate().planetRasiD1Sign(PlanetName.SUN, birth());

        assertEquals(1, transport.urls.size());
        assertEquals(VedAstroClient.DEFAULT_BASE_URL + "/PlanetRasiD1Sign", transport.urls.get(0));

        var body = transport.lastBody();
        assertEquals("test-key", body.get("APIKey"));
        assertEquals("Sun", body.get("planetName"));
        var time = Json.asMap(body.get("time"));
        assertEquals("14:30 25/10/1992 +05:30", time.get("StdTime"));
        assertEquals("Mumbai", Json.asMap(time.get("Location")).get("Name"));
    }

    @Test
    @DisplayName("omits the API key entirely on the free tier")
    void freeTierOmitsKey() {
        var transport = new FakeTransport();
        var client = VedAstroClient.builder().transport(transport).silent(true).build();
        assertFalse(client.hasApiKey());

        client.calculate().houseSignName(org.vedastro.calculate.HouseName.HOUSE1, birth());

        assertFalse(transport.lastBody().containsKey("APIKey"));
    }

    @Test
    @DisplayName("sends the client's default ayanamsa, and a scoped one only inside the scope")
    void sendsAyanamsa() {
        var transport = new FakeTransport();
        var client = VedAstroClient.builder()
                .transport(transport).silent(true)
                .defaultAyanamsa(Ayanamsa.LAHIRI)
                .build();

        client.calculate().ayanamsaDegree(birth());
        assertEquals("LAHIRI", transport.lastBody().get("Ayanamsa"));

        Object scoped = client.withAyanamsa(Ayanamsa.RAMAN, () ->
                client.calculate().ayanamsaDegree(birth()));
        assertEquals("RAMAN", transport.lastBody().get("Ayanamsa"));
        assertNotNull(scoped);

        // The override must not leak once the scope exits.
        client.calculate().ayanamsaDegree(birth());
        assertEquals("LAHIRI", transport.lastBody().get("Ayanamsa"));
    }

    @Test
    @DisplayName("a scoped ayanamsa is restored even when the action throws")
    void restoresAyanamsaAfterFailure() {
        var transport = new FakeTransport();
        var client = VedAstroClient.builder()
                .transport(transport).silent(true)
                .defaultAyanamsa(Ayanamsa.LAHIRI)
                .build();

        assertThrows(IllegalStateException.class, () ->
                client.withAyanamsa(Ayanamsa.RAMAN, () -> {
                    throw new IllegalStateException("boom");
                }));

        client.calculate().ayanamsaDegree(birth());
        assertEquals("LAHIRI", transport.lastBody().get("Ayanamsa"));
    }

    @Test
    @DisplayName("optional arguments are omitted when null and sent when set")
    void sendsOptionalArguments() {
        var transport = new FakeTransport();
        var client = client(transport);

        client.calculate().searchSourceText("Saturn", null);
        assertFalse(transport.lastBody().containsKey("topK"));
        assertFalse(transport.lastBody().containsKey("sourceName"));

        var options = new Calculators.SearchSourceTextOptions();
        options.topK = 3;
        options.sourceName = "Brihat-Parashara-Hora-Shastra";
        client.calculate().searchSourceText("Saturn", options);

        var body = transport.lastBody();
        // Numbers decode as Double, matching the other SDKs; asInt is the whole-number accessor.
        assertEquals(3.0, body.get("topK"));
        assertEquals(3, Json.asInt(body.get("topK"), -1));
        assertEquals("Brihat-Parashara-Hora-Shastra", body.get("sourceName"));
    }

    @Test
    @DisplayName("an explicit zero or false still reaches the API")
    void sendsFalsyOptionalArguments() {
        var transport = new FakeTransport();
        var client = client(transport);

        var options = new Calculators.AshtakavargaTransitPredictionOptions();
        options.useRawBindus = false;
        client.calculate().ashtakavargaTransitPrediction(
                PlanetName.SUN, 1, 27, birth(), options);

        // Null means "omit"; false must travel explicitly.
        assertEquals(Boolean.FALSE, transport.lastBody().get("useRawBindus"));
        assertTrue(transport.lastBody().containsKey("useRawBindus"));
    }

    @Test
    @DisplayName("unwraps a single-property payload, matching the other SDKs")
    void unwrapsSinglePropertyPayload() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200,
                "{\"Status\":\"Success\",\"Payload\":{\"result\":\"Libra\"}}", "application/json");

        Object result = client(transport).calculate().planetRasiD1Sign(PlanetName.SUN, birth());

        assertEquals("Libra", result);
    }

    @Test
    @DisplayName("keeps a multi-property payload as a map")
    void keepsMultiPropertyPayload() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200,
                "{\"Status\":\"Success\",\"Payload\":{\"Name\":\"Libra\",\"DegreesIn\":{\"TotalDegrees\":\"8.44\"}}}",
                "application/json");

        Object result = client(transport).calculate().planetRasiD1Sign(PlanetName.SUN, birth());

        var map = Json.asMap(result);
        assertEquals("Libra", map.get("Name"));
        assertTrue(map.containsKey("DegreesIn"));
    }

    @Test
    @DisplayName("returns SVG markup as a plain string")
    void returnsSvgForChartEndpoints() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200, "<svg viewBox=\"0 0 10 10\"></svg>", "image/svg+xml");

        Object result = client(transport).calculate().southIndianChart(birth());

        assertInstanceOf(String.class, result);
        assertTrue(((String) result).startsWith("<svg"));
    }

    @Test
    @DisplayName("turns a Fail status into an ApiException carrying the endpoint")
    void raisesApiExceptionOnFailStatus() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200,
                "{\"Status\":\"Fail\",\"Payload\":\"Free tier rate limit exceeded (5 calls/minute).\"}",
                "application/json");

        var failure = assertThrows(ApiException.class, () ->
                client(transport).calculate().planetRasiD1Sign(PlanetName.SUN, birth()));

        assertEquals("PlanetRasiD1Sign", failure.getEndpoint());
        assertEquals(200, failure.getStatusCode());
        assertTrue(failure.getMessage().contains("rate limit"));
    }

    @Test
    @DisplayName("raises ApiException for a non-success status and for malformed JSON")
    void raisesApiExceptionForBadResponses() {
        var transport = new FakeTransport();
        var client = client(transport);

        transport.response = new Transport.Response(500, "upstream exploded", "text/plain");
        assertThrows(ApiException.class, () -> client.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));

        transport.response = new Transport.Response(200, "not json at all", "application/json");
        assertThrows(ApiException.class, () -> client.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));

        transport.response = new Transport.Response(200, "{\"Status\":\"Success\"}", "application/json");
        assertThrows(ApiException.class, () -> client.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));
    }

    @Test
    @DisplayName("never echoes the API key in an error message")
    void redactsTheApiKey() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200,
                "{\"Status\":\"Fail\",\"Payload\":\"bad key secret-key-123\"}", "application/json");

        var client = VedAstroClient.builder()
                .apiKey("secret-key-123").transport(transport).silent(true).build();

        var failure = assertThrows(ApiException.class, () ->
                client.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));

        assertFalse(failure.getMessage().contains("secret-key-123"));
        assertTrue(failure.getMessage().contains("[redacted]"));
    }

    @Test
    @DisplayName("propagates a transport failure and restores the interrupt flag")
    void surfacesTransportFailures() {
        var transport = new FakeTransport();
        transport.failure = new VedAstroException("vedastro: HTTP request failed");
        var client = client(transport);

        assertThrows(VedAstroException.class, () ->
                client.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));

        // An interruption becomes a VedAstroException and must not swallow the flag.
        var interrupting = new Transport() {
            @Override
            public Response post(String url, String body) throws InterruptedException {
                throw new InterruptedException("cancelled");
            }
        };
        var interruptClient = VedAstroClient.builder().transport(interrupting).silent(true).build();
        try {
            assertThrows(VedAstroException.class, () ->
                    interruptClient.calculate().planetRasiD1Sign(PlanetName.SUN, birth()));
            assertTrue(Thread.interrupted(), "interrupt flag should be restored");
        } finally {
            Thread.interrupted(); // clear for the next test
        }
    }

    @Test
    @DisplayName("call() reaches an endpoint that has no generated method")
    void callsByNameForNewEndpoints() {
        var transport = new FakeTransport();
        transport.response = new Transport.Response(200,
                "{\"Status\":\"Success\",\"Payload\":{\"result\":42}}", "application/json");

        Object result = client(transport).call("SomethingNewOnTheServer",
                Map.of("time", birth()));

        assertEquals(42.0, result);
        assertEquals(VedAstroClient.DEFAULT_BASE_URL + "/SomethingNewOnTheServer", transport.urls.get(0));
    }

    @Test
    @DisplayName("rejects a blank endpoint name")
    void rejectsBlankEndpoint() {
        var transport = new FakeTransport();
        assertThrows(IllegalArgumentException.class, () -> client(transport).call("  ", Map.of()));
    }

    @Test
    @DisplayName("validate the client builder's arguments")
    void validatesBuilderInput() {
        assertThrows(IllegalArgumentException.class, () -> VedAstroClient.builder().baseUrl(" "));
        assertThrows(IllegalArgumentException.class, () -> VedAstroClient.builder().timeout(null));
        assertThrows(IllegalArgumentException.class, () -> VedAstroClient.builder().transport(null));
        assertThrows(IllegalArgumentException.class, () -> VedAstroClient.builder().timeout(java.time.Duration.ZERO));

        // A trailing slash is normalised so URLs never double up.
        var transport = new FakeTransport();
        var client = VedAstroClient.builder().baseUrl("https://example.test/api/")
                .transport(transport).silent(true).build();
        client.calculate().planetRasiD1Sign(PlanetName.SUN, birth());
        assertEquals("https://example.test/api/PlanetRasiD1Sign", transport.urls.get(0));
    }

    @Test
    @DisplayName("applies no deadline by default, and honours one when the caller sets it")
    void appliesNoDeadlineByDefault() throws Exception {
        // A calculation can take milliseconds or minutes, so the library must not guess.
        var transportField = VedAstroClient.class.getDeclaredField("transport");
        transportField.setAccessible(true);

        var defaultTransport = (HttpTransport) transportField.get(
                VedAstroClient.builder().silent(true).build());
        assertNull(defaultTransport.requestTimeout(), "no request deadline by default");

        var limitedTransport = (HttpTransport) transportField.get(
                VedAstroClient.builder().silent(true).timeout(java.time.Duration.ofSeconds(42)).build());
        assertEquals(java.time.Duration.ofSeconds(42), limitedTransport.requestTimeout(),
                "an explicit timeout reaches the transport");
    }
}
