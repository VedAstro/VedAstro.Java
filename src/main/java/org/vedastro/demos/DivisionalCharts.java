package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.calculate.PlanetName;

/**
 * DEMO: Divisional charts (vargas).
 *
 * <p>USE CASE: read the same planet in D1, D9, D10 and D12
 * <p>DIFFICULTY: Intermediate
 *
 * <p>A varga divides each sign into finer parts, and a planet can occupy a different sign in
 * each one. D9 (Navamsha) is used for marriage and dharma, D10 (Dashamsha) for career, and D12
 * (Dwadashamsha) for parents.
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.DivisionalCharts}
 */
public final class DivisionalCharts {

    private DivisionalCharts() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        System.out.println("Sun sign in each divisional chart:");

        Object d1 = client.calculate().planetRasiD1Sign(PlanetName.SUN, birth);
        System.out.println("  D1  (Rasi):         " + DemoSupport.field(d1, "Name"));
        DemoSupport.pace();

        Object d9 = client.calculate().planetNavamshaD9Sign(PlanetName.SUN, birth);
        System.out.println("  D9  (Navamsha):     " + DemoSupport.field(d9, "Name"));
        DemoSupport.pace();

        Object d10 = client.calculate().planetDashamamshaD10Sign(PlanetName.SUN, birth);
        System.out.println("  D10 (Dashamsha):    " + DemoSupport.field(d10, "Name"));
        DemoSupport.pace();

        Object d12 = client.calculate().planetDwadashamshaD12Sign(PlanetName.SUN, birth);
        System.out.println("  D12 (Dwadashamsha): " + DemoSupport.field(d12, "Name"));
        DemoSupport.pace();

        // Whole-chart variants return every house in one call.
        Object houses = client.calculate().allHouseNavamshaSign(birth);
        System.out.println();
        System.out.println("All 12 houses in D9: " + houses);
    }
}
