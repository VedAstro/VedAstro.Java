package org.vedastro.demos;

import java.util.List;
import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;

/**
 * DEMO: Marriage compatibility - the 16-factor Kuta analysis.
 *
 * <p>USE CASE: check whether two birth charts are considered compatible
 * <p>DIFFICULTY: Beginner
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.MarriageCompatibility}
 */
public final class MarriageCompatibility {

    private MarriageCompatibility() {
    }

    public static void main(String[] args) {
        VedAstroClient client = DemoSupport.client();

        Time person1 = Time.of("23:40 31/12/1996 +09:00",
                GeoLocation.of("Tokyo", 139.83, 35.65));
        Time person2 = Time.of("14:30 15/06/1997 -05:00",
                GeoLocation.of("New York", -74.006, 40.7128));

        System.out.println("Calculating compatibility... (this may take a few seconds)");
        Object report = client.calculate().matchReport(person1, person2);
        var match = Json.asMap(report);

        System.out.println("Overall compatibility: " + match.get("KutaScore") + "/100");
        System.out.println("Status: " + Json.asMap(match.get("Summary")).get("ScoreSummary"));
        System.out.println();

        // Each factor carries a Nature of Good, Bad, or Neutral.
        List<Object> predictions = Json.asList(match.get("PredictionList"));
        System.out.println(predictions.size() + "-factor Kuta analysis:");
        for (Object item : predictions) {
            var kuta = Json.asMap(item);
            System.out.println("  " + marker(Json.asString(kuta.get("Nature"), ""))
                    + " " + kuta.get("Name") + ": " + kuta.get("Nature"));
        }

        // INTERPRETING THE SCORE (classical 36-point scale, normalised to 100 here)
        //   33-36 excellent    25-32 good    18-24 average    below 18 poor
        // Nadi Kuta (health and progeny) is traditionally weighted most heavily.
        // A low score indicates challenges, not destiny - treat it as one input.
    }

    private static String marker(String nature) {
        return switch (nature) {
            case "Good" -> "[ok]";
            case "Bad" -> "[  ]";
            default -> "[ ?? ]";
        };
    }
}
