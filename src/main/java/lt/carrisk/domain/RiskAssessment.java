package lt.carrisk.domain;

import java.util.List;

public record RiskAssessment(int score, RiskLevel level, List<String> reasons, List<String> recommendations) {
    public RiskAssessment {
        reasons = List.copyOf(reasons);
        recommendations = List.copyOf(recommendations);
    }

    public RiskAssessment(int score, RiskLevel level, List<String> reasons) {
        this(score, level, reasons, List.of());
    }
}
