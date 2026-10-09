# Quick start

Requires **Java 21 or newer**. There is nothing else to install — no native code, no ephemeris
files, and no third-party runtime dependencies.

## 1. Add the dependency

Maven:

```xml
<dependency>
  <groupId>org.vedastro</groupId>
  <artifactId>vedastro</artifactId>
  <version>1.0.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'org.vedastro:vedastro:1.0.0'
```

## 2. Make a calculation

Save this as `src/main/java/Main.java`:

```java
import org.vedastro.Calculate;
import org.vedastro.GeoLocation;
import org.vedastro.Time;
import org.vedastro.calculate.PlanetName;

public class Main {
    public static void main(String[] args) {
        // 'FreeAPIUser' is the free-tier key (5 requests per minute).
        // For a paid key, set VEDASTRO_API_KEY and read it with System.getenv.
        Calculate.setApiKey("FreeAPIUser");

        // Time format: "HH:MM DD/MM/YYYY +TZ:TZ".
        // GeoLocation takes the name, then LONGITUDE, then latitude.
        Time birth = Time.of("14:30 25/10/1992 +05:30",
                GeoLocation.of("Mumbai", 72.8777, 19.0760));

        Object result = Calculate.planetRasiD1Sign(PlanetName.SUN, birth);
        System.out.println("Sun Sign: " + Calculate.name(result)); // Libra
    }
}
```

## 3. Run it

```bash
mvn -q compile exec:java -Dexec.mainClass=Main
```

Expected output:

```
Sun Sign: Libra
```

## Where to go next

- **Runnable demos** — `./mvnw -q exec:java` runs the quick start; see the [demo list](README.md#-common-use-cases--demo-files)
  for the other eleven, for example
  `./mvnw -q exec:java -Dexec.mainClass=org.vedastro.demos.DailyPanchanga`
- **Results are dynamic** — calculators return `Object`. Use `Json.asMap`, `Json.asList`,
  `Json.asString` and `Json.asInt` rather than casting blindly.
- **Optional arguments** — thirty calculators have an options class; omit it for the server
  defaults, or set only the fields you need.
- **Servers** — build one `VedAstroClient` at start-up and share it; it is thread-safe. See
  [Using it in a server](README.md#-using-it-in-a-server).
- **Rate limits** — the free tier allows five requests per minute, so pace calls 13 seconds apart.
- **Errors** — catch `ApiException` for API failures and `VedAstroException` for transport
  failures. The API key is always redacted.
- **Common problems** — [FAQ](FAQ.md)
