package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.rules.RiskRule;
import lt.carrisk.rules.RuleResult;

import java.util.List;

public class RiskAssessmentService {

    private final CarDataValidator validator;
    private final List<RiskRule> rules;

    public RiskAssessmentService(CarDataValidator validator, List<RiskRule> rules) {
        this.validator = validator;
        this.rules = List.copyOf(rules);
    }

    public RiskAssessment assess(Car car) {
        validator.validate(car);

        List<RuleResult> triggered = rules.stream()
                .map(rule -> rule.evaluate(car))
                .filter(RuleResult::addsRisk)
                .toList();

        int score = triggered.stream().mapToInt(RuleResult::points).sum();
        List<String> reasons = triggered.stream().map(RuleResult::reason).toList();

        boolean hasCriticalResult = triggered.stream().anyMatch(RuleResult::critical);
        RiskLevel level = hasCriticalResult ? RiskLevel.HIGH : RiskLevel.fromScore(score);

        return new RiskAssessment(score, level, reasons);
    }
}