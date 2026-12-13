package lt.carrisk.tenant;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.service.RiskAssessmentService;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantSettingsTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private static final Car DEMO_CAR = new Car("Audi", "A6", 2016, 180_000, 9_500.0, ServiceHistory.PARTIAL,
            List.of(new Defect(DefectCategory.BODY, DefectSeverity.MINOR)));

    @Test
    void defaultSettings_areStage2RulesPlusMileagePerYearLimits() {
        assertEquals(new TenantSettings(200_000, 300_000, 15, 7, 13, 15_000, 50_000), TenantSettings.DEFAULT);
    }

    @Test
    void sameCar_differentTenantSettings_giveDifferentResult() {
        TenantSettings stricter = new TenantSettings(150_000, 250_000, 12, 5, 10, 15_000, 50_000);

        RiskAssessment withDefaults = RiskAssessmentService.forSettings(TenantSettings.DEFAULT, FIXED_CLOCK).assess(DEMO_CAR);
        RiskAssessment withStricter = RiskAssessmentService.forSettings(stricter, FIXED_CLOCK).assess(DEMO_CAR);

        assertEquals(3, withDefaults.score());
        assertEquals(RiskLevel.LOW, withDefaults.level());
        assertEquals(6, withStricter.score());
        assertEquals(RiskLevel.MEDIUM, withStricter.level());
        assertTrue(withStricter.reasons().contains("Didelė rida (180000 km > 150000 km)"));
    }

    @Test
    void validate_rejectsLimitsInWrongOrder() {
        TenantSettings wrong = new TenantSettings(300_000, 200_000, 15, 13, 7, 15_000, 50_000);

        assertEquals(List.of(
                "Labai didelės ridos riba turi būti didesnė už didelės ridos ribą",
                "Aukštos rizikos riba turi būti didesnė už vidutinės rizikos ribą"), wrong.validate());
    }

    @Test
    void validate_acceptsDefaultSettings() {
        assertEquals(List.of(), TenantSettings.DEFAULT.validate());
    }
}
