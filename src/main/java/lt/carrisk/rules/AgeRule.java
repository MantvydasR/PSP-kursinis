package lt.carrisk.rules;

import lt.carrisk.domain.Car;

import java.time.Clock;
import java.time.Year;

public class AgeRule implements RiskRule {

    static final int AGE_LIMIT_YEARS = 15;
    static final int POINTS = 2;

    private final Clock clock;

    public AgeRule(Clock clock) {
        this.clock = clock;
    }

    @Override
    public RuleResult evaluate(Car car) {
        int age = Year.now(clock).getValue() - car.year();
        if (age > AGE_LIMIT_YEARS) {
            return RuleResult.of(POINTS,
                    "Senas automobilis (" + age + " m. > " + AGE_LIMIT_YEARS + " m.)");
        }
        return RuleResult.noRisk();
    }
}