package org.vedastro.demos;

import java.time.ZonedDateTime;
import java.time.ZoneId;
import org.vedastro.GeoLocation;
import org.vedastro.Json;
import org.vedastro.Time;
import org.vedastro.VedAstroClient;

/**
 * DEMO: Daily Panchanga - the five limbs of the Vedic calendar.
 *
 * <p>USE CASE: Tithi, Nakshatra, Yoga and Karana for today at a location
 * <p>DIFFICULTY: Beginner
 *
 * <p>Panchanga is reckoned from local sunrise, so the location matters.
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.DailyPanchanga}
 */
public final class DailyPanchanga {

    private DailyPanchanga() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        GeoLocation mumbai = GeoLocation.of("Mumbai", 72.8777, 19.0760);
        Time today = Time.from(ZonedDateTime.now(ZoneId.of("Asia/Kolkata")), mumbai);

        // LunarDay returns an object; the others unwrap to strings.
        Object tithi = client.calculate().lunarDay(today);
        var tithiFields = Json.asMap(tithi);
        System.out.println("Tithi:     " + tithiFields.get("Name") + " (" + tithiFields.get("Paksha") + ")");

        DemoSupport.pace();
        System.out.println("Nakshatra: " + client.calculate().moonConstellation(today));

        DemoSupport.pace();
        Object yoga = client.calculate().nithyaYoga(today);
        System.out.println("Yoga:      " + Json.asMap(yoga).get("Name"));

        DemoSupport.pace();
        System.out.println("Karana:    " + client.calculate().karana(today));

        DemoSupport.pace();
        System.out.println("Sunrise:   " + client.calculate().sunriseTime(today));
    }
}
