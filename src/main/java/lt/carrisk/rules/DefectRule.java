package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;

import java.util.stream.Collectors;

public class DefectRule implements RiskRule {

    @Override
    public RuleResult evaluate(Car car) {
        if (car.defects().isEmpty()) {
            return RuleResult.noRisk();
        }
        int points = car.defects().stream()
                .mapToInt(Defect::riskPoints)
                .sum();
        String reason = "Defektai: " + car.defects().stream()
                .map(Defect::describe)
                .collect(Collectors.joining(", "));

        boolean hasCriticalDefect = car.defects().stream().anyMatch(Defect::isCritical);
        return hasCriticalDefect
                ? RuleResult.critical(points, reason + " – yra kritinis defektas")
                : RuleResult.of(points, reason);
    }
}