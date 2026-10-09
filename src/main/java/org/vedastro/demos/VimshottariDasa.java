package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;

/**
 * DEMO: Vimshottari Dasa timeline.
 *
 * <p>USE CASE: list the planetary periods covering a range of years
 * <p>DIFFICULTY: Intermediate
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.VimshottariDasa}
 */
public final class VimshottariDasa {

    private VimshottariDasa() {
    }

    public static void main(String[] args) {
        VedAstroClient client = DemoSupport.client();

        GeoLocation mumbai = GeoLocation.of("Mumbai", 72.8777, 19.0760);
        Time birth = Time.of("14:30 25/10/1992 +05:30", mumbai);
        Time start = Time.of("00:00 01/01/2020 +05:30", mumbai);
        Time end = Time.of("23:59 31/12/2030 +05:30", mumbai);

        // The convenient overload omits optional arguments and uses the server defaults.
        Object timeline = client.calculate().dasaAtRange(birth, start, end);
        System.out.println("Dasa periods, 2020-2030 (server defaults):");
        System.out.println(Json.encode(timeline));

        // The full overload tunes the nesting depth and scan precision.
        var options = new org.vedastro.calculate.Calculators.DasaAtRangeOptions();
        options.levels = 2;            // Mahadasa -> Bhukti
        options.precisionHours = 100;  // coarser scan, faster response
        Object tuned = client.calculate().dasaAtRange(birth, start, end, options);
        System.out.println();
        System.out.println("Same range, levels=2 and precisionHours=100:");
        System.out.println(Json.encode(tuned));
    }
}
