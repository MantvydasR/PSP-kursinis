package lt.carrisk.rules;

import java.util.List;

public record RuleResult(int points, String reason, boolean critical, List<String> recommendations) {

    private static final RuleResult NO_RISK = new RuleResult(0, null, false, List.of());

    public RuleResult {
        recommendations = List.copyOf(recommendations);
    }

    public RuleResult(int points, String reason, boolean critical) {
        this(points, reason, critical, List.of());
    }

    public static RuleResult noRisk() {
        return NO_RISK;
    }

    public static RuleResult of(int points, String reason) {
        return new RuleResult(points, reason, false);
    }

    public static RuleResult critical(int points, String reason) {
        return new RuleResult(points, reason, true);
    }

    public static RuleResult of(int points, String reason, List<String> recommendations) {
        return new RuleResult(points, reason, false, recommendations);
    }

    public static RuleResult critical(int points, String reason, List<String> recommendations) {
        return new RuleResult(points, reason, true, recommendations);
    }

    public boolean addsRisk() {
        return points > 0;
    }
}
