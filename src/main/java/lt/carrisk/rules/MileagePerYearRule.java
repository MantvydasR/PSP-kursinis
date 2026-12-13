package lt.carrisk.rules;

import lt.carrisk.domain.Car;

import java.time.Clock;
import java.time.Year;
import java.util.List;

public class MileagePerYearRule implements RiskRule {

    public static final int EXPECTED_KM_PER_YEAR = 15_000;
    public static final int HIGH_KM_PER_YEAR = 50_000;
    static final int MIN_AGE_YEARS = 2;
    static final int LOWER_THAN_USUAL_PERCENT = 80;
    static final int VERY_LOW_PERCENT = 50;
    static final int LOWER_THAN_USUAL_POINTS = 2;
    static final int VERY_LOW_POINTS = 4;
    static final int HIGH_USAGE_POINTS = 2;

    private static final String CHECK_MILEAGE = "Patikrinkite ridos istoriją pagal VIN (pvz. carvertical.com) "
            + "ir palyginkite su techninių apžiūrų įrašais";

    private final Clock clock;
    private final int expectedKmPerYear;
    private final int highKmPerYear;

    public MileagePerYearRule(Clock clock) {
        this(clock, EXPECTED_KM_PER_YEAR, HIGH_KM_PER_YEAR);
    }

    public MileagePerYearRule(Clock clock, int expectedKmPerYear, int highKmPerYear) {
        this.clock = clock;
        this.expectedKmPerYear = expectedKmPerYear;
        this.highKmPerYear = highKmPerYear;
    }

    @Override
    public RuleResult evaluate(Car car) {
        int age = Year.now(clock).getValue() - car.year();
        if (age < MIN_AGE_YEARS) {
            return RuleResult.noRisk();
        }
        int expectedKm = expectedKmPerYear * age;
        int percent = (int) ((long) car.mileageKm() * 100 / expectedKm);
        String comparison = car.mileageKm() + " km, tikėtina ~" + expectedKm + " km (" + percent + " %)";

        if (percent < VERY_LOW_PERCENT) {
            return RuleResult.of(VERY_LOW_POINTS,
                    "Labai maža rida: " + comparison + " – didelė atsukimo tikimybė",
                    List.of(CHECK_MILEAGE));
        }
        if (percent < LOWER_THAN_USUAL_PERCENT) {
            return RuleResult.of(LOWER_THAN_USUAL_POINTS,
                    "Rida mažesnė nei įprasta: " + comparison,
                    List.of(CHECK_MILEAGE));
        }
        int kmPerYear = car.mileageKm() / age;
        if (kmPerYear > highKmPerYear) {
            return RuleResult.of(HIGH_USAGE_POINTS,
                    "Intensyvus naudojimas: ~" + kmPerYear + " km per metus (> " + highKmPerYear + ")",
                    List.of("Išsiaiškinkite, ar automobilis nebuvo naudotas taksi ar kurjerių veikloje; "
                            + "apžiūrėkite sėdynių, vairo ir pedalų nusidėvėjimą"));
        }
        return RuleResult.noRisk();
    }
}
