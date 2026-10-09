package org.vedastro.demos;

import java.time.ZonedDateTime;
import java.time.ZoneId;
import org.vedastro.GeoLocation;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.calculate.PlanetName;

/**
 * DEMO: Current planetary positions.
 *
 * <p>USE CASE: show where every planet sits right now for a given place
 * <p>DIFFICULTY: Beginner
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.CurrentPlanets}
 */
public final class CurrentPlanets {

    private CurrentPlanets() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        GeoLocation mumbai = GeoLocation.of("Mumbai", 72.8777, 19.0760);
        // Pass a ZonedDateTime already in the target zone: the SDK keeps its offset.
        Time now = Time.from(ZonedDateTime.now(ZoneId.of("Asia/Kolkata")), mumbai);

        PlanetName[] planets = {
                PlanetName.SUN, PlanetName.MOON, PlanetName.MARS, PlanetName.MERCURY,
                PlanetName.JUPITER, PlanetName.VENUS, PlanetName.SATURN,
                PlanetName.RAHU, PlanetName.KETU
        };

        System.out.println("Current planetary positions:");
        for (PlanetName planet : planets) {
            Object sign = client.calculate().planetRasiD1Sign(planet, now);
            Object star = client.calculate().planetConstellation(planet, now);
            System.out.println("  " + planet + ": " + DemoSupport.field(sign, "Name") + " in " + star);
            DemoSupport.pace();
        }
    }
}
