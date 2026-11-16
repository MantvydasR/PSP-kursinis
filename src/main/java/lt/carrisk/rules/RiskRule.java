package lt.carrisk.rules;

import lt.carrisk.domain.Car;

public interface RiskRule {
    RuleResult evaluate(Car car);
}