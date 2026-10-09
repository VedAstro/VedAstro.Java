package org.vedastro.demos;

import org.vedastro.Calculate;
import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.calculate.PlanetName;

/**
 * DEMO: Quick Start - your first Vedic astrology calculation.
 *
 * <p>USE CASE: learn the absolute basics in a few lines of code
 * <p>DIFFICULTY: Beginner
 *
 * <p>RUN: {@code mvn -q exec:java}
 *
 * <p>EXPECTED OUTPUT:
 * <pre>
 * Sun Sign: Libra
 * </pre>
 */
public final class QuickStart {

    private QuickStart() {
    }

    public static void main(String[] args) {
        // Step 1: set the API key.
        // Free tier: 'FreeAPIUser' (5 requests per minute).
        // Paid tier: read it from the environment, never from source.
        Calculate.setApiKey(System.getenv().getOrDefault("VEDASTRO_API_KEY", "FreeAPIUser"));

        // Step 2: define the birth time and location.
        // Format: "HH:MM DD/MM/YYYY +TZ:TZ", and GeoLocation takes longitude before latitude.
        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        // Step 3: make the calculation. PlanetRasiD1Sign returns an object with a Name field.
        Object result = Calculate.planetRasiD1Sign(PlanetName.SUN, birth);

        // Step 4: read the field and print it.
        System.out.println("Sun Sign: " + Calculate.name(result));
    }
}
