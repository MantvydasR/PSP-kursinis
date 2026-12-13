package lt.carrisk.quality;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.tenant.TenantSettings;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CorrectnessDataset {

    public static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    public static final String ERROR = "KLAIDA";

    public static final TenantSettings DEFAULT_PROFILE = TenantSettings.DEFAULT;

    public static final TenantSettings STRICT_PROFILE = new TenantSettings(150_000, 250_000, 12, 5, 10, 10_000, 40_000);

    public record Case(int nr, String description, String profile, Car car, Integer expectedScore, String expectedLevel) {

        public boolean expectsError() {
            return ERROR.equals(expectedLevel);
        }

        public TenantSettings settings() {
            return CorrectnessDataset.profile(profile);
        }
    }

    private CorrectnessDataset() {
    }

    public static TenantSettings profile(String name) {
        return switch (name) {
            case "NUMATYTAS" -> DEFAULT_PROFILE;
            case "GRIEZTAS" -> STRICT_PROFILE;
            default -> throw new IllegalArgumentException("Nežinomas profilis: " + name);
        };
    }

    public static List<Case> load() {
        InputStream input = CorrectnessDataset.class.getResourceAsStream("/correctness/dataset.csv");
        if (input == null) {
            throw new IllegalStateException("Nerastas failas correctness/dataset.csv");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            List<Case> cases = new ArrayList<>();
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    cases.add(parse(line));
                }
            }
            return cases;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Case parse(String line) {
        String[] p = line.split(";", -1);
        int nr = Integer.parseInt(p[0]);
        Car car = new Car("Testas", "Nr" + nr, toInteger(p[3]), toInteger(p[4]), 10_000.0,
                ServiceHistory.valueOf(p[5]), defects(p[6]));
        return new Case(nr, p[1], p[2], car, toInteger(p[7]), p[8]);
    }

    private static Integer toInteger(String text) {
        return text.isEmpty() || text.equals("-") ? null : Integer.parseInt(text);
    }

    private static List<Defect> defects(String text) {
        if (text.equals("-")) {
            return List.of();
        }
        return Arrays.stream(text.split(","))
                .map(item -> item.split(":"))
                .map(pair -> new Defect(DefectCategory.valueOf(pair[0]), DefectSeverity.valueOf(pair[1])))
                .toList();
    }
}
