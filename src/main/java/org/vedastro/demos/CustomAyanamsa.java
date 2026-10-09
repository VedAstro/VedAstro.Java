package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.calculate.Ayanamsa;

/**
 * DEMO: Choosing an ayanamsa.
 *
 * <p>USE CASE: compare the same chart under different ayanamsa systems
 * <p>DIFFICULTY: Intermediate
 *
 * <p>The ayanamsa is the gap between the tropical and sidereal zodiacs, and the choice can
 * shift a planet by up to about three degrees - enough to change its sign near a boundary.
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.CustomAyanamsa}
 */
public final class CustomAyanamsa {

    private CustomAyanamsa() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        System.out.println("Ayanamsa degree at birth, by system:");
        for (Ayanamsa ayanamsa : new Ayanamsa[]{
                Ayanamsa.LAHIRI, Ayanamsa.RAMAN, Ayanamsa.KRISHNAMURTI, Ayanamsa.FAGAN_BRADLEY}) {

            // withAyanamsa scopes the choice to this thread for the duration of the lambda,
            // so two server threads can use different systems at the same time.
            Object degree = client.withAyanamsa(ayanamsa, () -> client.calculate().ayanamsaDegree(birth));
            System.out.printf("  %-16s %s%n", ayanamsa.wireValue(),
                    Json.asMap(degree).get("DegreeMinuteSecond"));
            DemoSupport.pace();
        }

        System.out.println();
        System.out.println("Omit the ayanamsa entirely to accept the server default, which measures as Lahiri.");
    }
}
