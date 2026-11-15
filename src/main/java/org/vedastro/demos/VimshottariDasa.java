package org.vedastro.demos;

import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;
import org.vedastro.calculate.Calculators;
import org.vedastro.calculate.DasaSystem;

/**
 * DEMO: Vimshottari Dasa life timeline.
 *
 * <p>USE CASE: list every planetary period in the system-defined life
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

        // The convenient overload omits optional arguments and uses the server defaults.
        Object timeline = client.calculate().dasaForLife(birth);
        System.out.println("Vimshottari life, server defaults:");
        System.out.println(Json.encode(timeline));

        // The full overload selects the starting rule and the nesting depth.
        var options = new Calculators.DasaForLifeOptions();
        options.system = DasaSystem.VIMSHOTTARI_JANMA; // Moon-based Janma
        options.depth = 2;                             // Mahadasa -> Bhukti
        Object tuned = client.calculate().dasaForLife(birth, options);
        System.out.println();
        System.out.println("Janma Vimshottari, depth=2:");
        System.out.println(Json.encode(tuned));
    }
}
