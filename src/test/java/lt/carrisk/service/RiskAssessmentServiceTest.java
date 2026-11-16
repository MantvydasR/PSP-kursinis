package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.InvalidCarDataException;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.rules.AgeRule;
import lt.carrisk.rules.DefectRule;
import lt.carrisk.rules.MileageRule;
import lt.carrisk.rules.ServiceHistoryRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RiskAssessmentServiceTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private RiskAssessmentService service;

    @BeforeEach
    void setUp() {
        service = new RiskAssessmentService(
                new CarDataValidator(FIXED_CLOCK),
                List.of(new MileageRule(), new AgeRule(FIXED_CLOCK), new ServiceHistoryRule(), new DefectRule()));
    }

    @Test
    void normalCase_goodCar_getsZeroPointsAndLowRisk() {
        Car car = new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL, List.of());

        RiskAssessment result = service.assess(car);

        assertEquals(0, result.score());
        assertEquals(RiskLevel.LOW, result.level());
        assertTrue(result.reasons().isEmpty());
    }

    @Test
    void normalCase_oldHighMileageCarsWithMinorDefects_areMediumRisk() {
        Car audi = new Car("Audi", "Q7", 2007, 250_000, 10_000.0, ServiceHistory.PARTIAL, twoMinorDefects());
        Car bmw = new Car("BMW", "E90", 2010, 315_000, 6_000.0, ServiceHistory.PARTIAL, twoMinorDefects());

        RiskAssessment audiResult = service.assess(audi);
        RiskAssessment bmwResult = service.assess(bmw);

        assertEquals(9, audiResult.score());
        assertEquals(RiskLevel.MEDIUM, audiResult.level());
        assertEquals(11, bmwResult.score());
        assertEquals(RiskLevel.MEDIUM, bmwResult.level());
    }

    @Test
    void edgeCase_mileageTiers() {
        RiskAssessment at300k = service.assess(goodCarWithMileage(300_000));
        RiskAssessment above300k = service.assess(goodCarWithMileage(300_001));

        assertEquals(3, at300k.score());
        assertEquals(5, above300k.score());
    }

    @Test
    void edgeCase_ageLimitIsMoreThan15Years() {
        RiskAssessment fifteenYearsOld = service.assess(goodCarFromYear(2011));
        RiskAssessment sixteenYearsOld = service.assess(goodCarFromYear(2010));

        assertEquals(0, fifteenYearsOld.score());
        assertEquals(2, sixteenYearsOld.score());
    }

    @Test
    void edgeCase_exactly200000km_doesNotAddMileagePoints() {
        Car car = new Car("Audi", "A4", 2018, 200_000, 11_900.0, ServiceHistory.PARTIAL,
                List.of(new Defect(DefectCategory.BODY, DefectSeverity.MINOR)));

        RiskAssessment result = service.assess(car);

        assertEquals(3, result.score());
        assertEquals(RiskLevel.LOW, result.level());
    }

    @Test
    void edgeCase_riskLevelThresholds() {
        assertEquals(RiskLevel.LOW, RiskLevel.fromScore(6));
        assertEquals(RiskLevel.MEDIUM, RiskLevel.fromScore(7));
        assertEquals(RiskLevel.MEDIUM, RiskLevel.fromScore(12));
        assertEquals(RiskLevel.HIGH, RiskLevel.fromScore(13));
    }

    @Test
    void minorDefectsEverywhere_onGoodCar_stayLowRisk() {
        List<Defect> minorEverywhere = Arrays.stream(DefectCategory.values())
                .map(category -> new Defect(category, DefectSeverity.MINOR))
                .toList();
        Car car = new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL, minorEverywhere);

        RiskAssessment result = service.assess(car);

        assertEquals(6, result.score());
        assertEquals(RiskLevel.LOW, result.level());
    }

    @Test
    void defectWeighting_moderateGearboxIsRiskierThanModerateBody() {
        RiskAssessment gearbox = service.assess(carWithSingleDefect(DefectCategory.TRANSMISSION, DefectSeverity.MODERATE));
        RiskAssessment body = service.assess(carWithSingleDefect(DefectCategory.BODY, DefectSeverity.MODERATE));

        assertEquals(9, gearbox.score());
        assertEquals(RiskLevel.MEDIUM, gearbox.level());
        assertEquals(3, body.score());
        assertEquals(RiskLevel.LOW, body.level());
    }

    @Test
    void criticalDefect_alwaysMeansHighRisk_evenWithLowScore() {
        Car car = carWithSingleDefect(DefectCategory.BRAKES, DefectSeverity.CRITICAL);

        RiskAssessment result = service.assess(car);

        assertEquals(10, result.score());
        assertEquals(RiskLevel.HIGH, result.level());
    }

    @Test
    void conflictCase_sameDefectCategoryTwice_isRejected() {
        Car car = new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL,
                List.of(new Defect(DefectCategory.BODY, DefectSeverity.MINOR),
                        new Defect(DefectCategory.BODY, DefectSeverity.MINOR)));

        InvalidCarDataException exception =
                assertThrows(InvalidCarDataException.class, () -> service.assess(car));

        assertEquals(List.of("Kiekviena defekto kategorija gali būti nurodyta tik vieną kartą"),
                exception.errors());
    }

    @Test
    void errorCase_negativeMileage_throwsWithClearMessage() {
        Car car = new Car("Toyota", "Corolla", 2019, -5, 13_500.0, ServiceHistory.FULL, List.of());

        InvalidCarDataException exception =
                assertThrows(InvalidCarDataException.class, () -> service.assess(car));

        assertEquals(List.of("Rida yra privaloma ir negali būti neigiama"), exception.errors());
    }

    @Test
    void errorCase_missingMileage_throws() {
        Car car = new Car("Toyota", "Corolla", 2019, null, 13_500.0, ServiceHistory.FULL, List.of());

        InvalidCarDataException exception =
                assertThrows(InvalidCarDataException.class, () -> service.assess(car));

        assertTrue(exception.errors().contains("Rida yra privaloma ir negali būti neigiama"));
    }

    private static List<Defect> twoMinorDefects() {
        return List.of(new Defect(DefectCategory.BRAKES, DefectSeverity.MINOR),
                new Defect(DefectCategory.BODY, DefectSeverity.MINOR));
    }

    private static Car goodCarWithMileage(int mileageKm) {
        return new Car("Toyota", "Corolla", 2019, mileageKm, 13_500.0, ServiceHistory.FULL, List.of());
    }

    private static Car goodCarFromYear(int year) {
        return new Car("Toyota", "Corolla", year, 120_000, 13_500.0, ServiceHistory.FULL, List.of());
    }

    private static Car carWithSingleDefect(DefectCategory category, DefectSeverity severity) {
        return new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL,
                List.of(new Defect(category, severity)));
    }
}