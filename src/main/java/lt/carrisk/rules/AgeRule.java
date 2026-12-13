package lt.carrisk.rules;

import lt.carrisk.domain.Car;

import java.time.Clock;
import java.time.Year;
import java.util.List;

public class AgeRule implements RiskRule {

    public static final int AGE_LIMIT_YEARS = 15;
    static final int POINTS = 2;

    private final Clock clock;
    private final int ageLimitYears;

    public AgeRule(Clock clock) {
        this(clock, AGE_LIMIT_YEARS);
    }

    public AgeRule(Clock clock, int ageLimitYears) {
        this.clock = clock;
        this.ageLimitYears = ageLimitYears;
    }

    @Override
    public RuleResult evaluate(Car car) {
        int age = Year.now(clock).getValue() - car.year();
        if (age > ageLimitYears) {
            return RuleResult.of(POINTS,
                    "Senas automobilis (" + age + " m. > " + ageLimitYears + " m.)",
                    List.of("Apžiūrėkite kėbulo ir dugno koroziją, guminių detalių ir stabdžių vamzdelių būklę"));
        }
        return RuleResult.noRisk();
    }
}
