package lt.carrisk.rules;

import lt.carrisk.domain.Car;

public class ServiceHistoryRule implements RiskRule {

    static final int PARTIAL_HISTORY_POINTS = 2;
    static final int NO_HISTORY_POINTS = 4;

    @Override
    public RuleResult evaluate(Car car) {
        int points = switch (car.serviceHistory()) {
            case FULL -> 0;
            case PARTIAL -> PARTIAL_HISTORY_POINTS;
            case NONE -> NO_HISTORY_POINTS;
        };
        if (points == 0) {
            return RuleResult.noRisk();
        }
        return RuleResult.of(points,
                "Nepilna serviso istorija (" + car.serviceHistory().label() + ")");
    }
}