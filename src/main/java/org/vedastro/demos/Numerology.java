package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;

/**
 * DEMO: Numerology - birth, destiny and Chaldean name numbers.
 *
 * <p>USE CASE: numerology report for a name and a birth date
 * <p>DIFFICULTY: Beginner
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.Numerology}
 */
public final class Numerology {

    private Numerology() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        String name = "John Doe";
        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        System.out.println("Numerology for " + name);
        System.out.println("-".repeat(50));

        // Numbers derived from the birth date alone.
        System.out.println("Birth number:   " + client.calculate().birthNumber(birth));
        DemoSupport.pace();
        System.out.println("Destiny number: " + client.calculate().destinyNumber(birth));
        DemoSupport.pace();

        // Name number (Chaldean), plus ruling planet and interpretation.
        Object prediction = client.calculate().nameNumberPrediction(name);
        var fields = Json.asMap(prediction);
        System.out.println("Name:           " + name);
        System.out.println("Number:         " + fields.get("Number"));
        System.out.println("Root number:    " + fields.get("RootNumber"));
        System.out.println("Ruling planet:  " + fields.get("Planet"));

        // The Prediction field is HTML formatted, so strip tags for a terminal.
        String html = Json.asString(fields.get("Prediction"), "");
        String plain = html.replaceAll("<[^>]+>", "");
        System.out.println("Interpretation: " + plain.substring(0, Math.min(400, plain.length())));
    }
}
