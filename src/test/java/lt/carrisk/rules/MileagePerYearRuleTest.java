package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.ServiceHistory;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MileagePerYearRuleTest {

    private static final Clock CLOCK_2026 = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);
    private final MileagePerYearRule rule = new MileagePerYearRule(CLOCK_2026);

    private static Car car(int year, int mileageKm) {
        return new Car("Testas", "X", year, mileageKm, 5_000.0, ServiceHistory.FULL, List.of());
    }

    @Test
    void lowerThanUsualMileage_addsTwoPointsAndCarVerticalRecommendation() {
        RuleResult result = rule.evaluate(car(2010, 150_000));

        assertEquals(2, result.points());
        assertTrue(result.reason().contains("tikėtina ~240000 km (62 %)"));
        assertTrue(result.recommendations().get(0).contains("carvertical.com"));
    }

    @Test
    void veryLowMileage_addsFourPoints() {
        RuleResult result = rule.evaluate(car(2010, 100_000));

        assertEquals(4, result.points());
        assertTrue(result.reason().startsWith("Labai maža rida"));
    }

    @Test
    void veryIntensiveUsage_addsTwoPoints() {
        assertEquals(2, rule.evaluate(car(2022, 210_000)).points());
    }

    @Test
    void carYoungerThanTwoYears_isNotChecked() {
        assertFalse(rule.evaluate(car(2025, 1_000)).addsRisk());
    }
}
