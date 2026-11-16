package lt.carrisk.domain;

import java.util.List;

public record RiskAssessment(int score, RiskLevel level, List<String> reasons) {
    public RiskAssessment {
        reasons = List.copyOf(reasons);
    }
}