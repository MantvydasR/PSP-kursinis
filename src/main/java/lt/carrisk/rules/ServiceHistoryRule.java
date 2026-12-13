package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.ServiceHistory;

import java.util.List;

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
        String recommendation = car.serviceHistory() == ServiceHistory.PARTIAL
                ? "Paprašykite turimų serviso sąskaitų ir paskutinio tepalų keitimo įrodymo"
                : "Prieš pirkdami atlikite pilną techninę diagnostiką servise";
        return RuleResult.of(points,
                "Nepilna serviso istorija (" + car.serviceHistory().label() + ")",
                List.of(recommendation));
    }
}
