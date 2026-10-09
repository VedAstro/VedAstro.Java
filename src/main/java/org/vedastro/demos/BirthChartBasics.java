package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.calculate.PlanetName;

/**
 * DEMO: Birth chart basics - the "big three" plus the birth constellation.
 *
 * <p>USE CASE: display Sun, Moon and Ascendant signs for a chart
 * <p>DIFFICULTY: Beginner
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.BirthChartBasics}
 */
public final class BirthChartBasics {

    private BirthChartBasics() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        // Ask the calculator for the planet's sign.
        Object sun = client.calculate().planetRasiD1Sign(PlanetName.SUN, birth);
        System.out.println("Sun:    " + DemoSupport.field(sun, "Name"));

        DemoSupport.pace();   // the free tier allows five calls per minute
        Object moon = client.calculate().planetRasiD1Sign(PlanetName.MOON, birth);
        System.out.println("Moon:   " + DemoSupport.field(moon, "Name"));

        DemoSupport.pace();
        // HouseSignName takes a house number; house 1 is the ascendant.
        Object rising = client.calculate().houseSignName(
                org.vedastro.calculate.HouseName.HOUSE1, birth);
        System.out.println("Rising: " + rising);

        DemoSupport.pace();
        Object constellation = client.calculate().moonConstellation(birth);
        System.out.println("Birth constellation: " + constellation);
    }
}
