package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.rules.AgeRule;
import lt.carrisk.rules.DefectRule;
import lt.carrisk.rules.HighMileageWithoutHistoryRule;
import lt.carrisk.rules.MileagePerYearRule;
import lt.carrisk.rules.MileageRule;
import lt.carrisk.rules.RiskRule;
import lt.carrisk.rules.RuleResult;
import lt.carrisk.rules.ServiceHistoryRule;
import lt.carrisk.tenant.TenantSettings;

import java.time.Clock;
import java.util.List;

public class RiskAssessmentService {

    private final CarDataValidator validator;
    private final List<RiskRule> rules;
    private final int mediumRiskFrom;
    private final int highRiskFrom;

    public RiskAssessmentService(CarDataValidator validator, List<RiskRule> rules) {
        this(validator, rules, RiskLevel.MEDIUM_THRESHOLD, RiskLevel.HIGH_THRESHOLD);
    }

    public RiskAssessmentService(CarDataValidator validator, List<RiskRule> rules,
                                 int mediumRiskFrom, int highRiskFrom) {
        this.validator = validator;
        this.rules = List.copyOf(rules);
        this.mediumRiskFrom = mediumRiskFrom;
        this.highRiskFrom = highRiskFrom;
    }

    public static RiskAssessmentService forSettings(TenantSettings settings, Clock clock) {
        List<RiskRule> rules = List.of(
                new MileageRule(settings.highMileageKm(), settings.veryHighMileageKm()),
                new AgeRule(clock, settings.maxCarAgeYears()),
                new ServiceHistoryRule(),
                new DefectRule(),
                new MileagePerYearRule(clock, settings.expectedKmPerYear(), settings.highKmPerYear()),
                new HighMileageWithoutHistoryRule(settings.highMileageKm()));
        return new RiskAssessmentService(new CarDataValidator(clock), rules,
                settings.mediumRiskFrom(), settings.highRiskFrom());
    }

    public RiskAssessment assess(Car car) {
        validator.validate(car);

        List<RuleResult> triggered = rules.stream()
                .map(rule -> rule.evaluate(car))
                .filter(RuleResult::addsRisk)
                .toList();

        int score = triggered.stream().mapToInt(RuleResult::points).sum();
        List<String> reasons = triggered.stream().map(RuleResult::reason).toList();
        List<String> recommendations = triggered.stream()
                .flatMap(result -> result.recommendations().stream())
                .distinct()
                .toList();

        boolean hasCriticalResult = triggered.stream().anyMatch(RuleResult::critical);
        RiskLevel level = hasCriticalResult
                ? RiskLevel.HIGH
                : RiskLevel.fromScore(score, mediumRiskFrom, highRiskFrom);

        return new RiskAssessment(score, level, reasons, recommendations);
    }
}
