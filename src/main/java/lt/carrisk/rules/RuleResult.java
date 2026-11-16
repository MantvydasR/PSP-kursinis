package lt.carrisk.rules;

public record RuleResult(int points, String reason, boolean critical) {

    private static final RuleResult NO_RISK = new RuleResult(0, null, false);

    public static RuleResult noRisk() {
        return NO_RISK;
    }

    public static RuleResult of(int points, String reason) {
        return new RuleResult(points, reason, false);
    }

    public static RuleResult critical(int points, String reason) {
        return new RuleResult(points, reason, true);
    }

    public boolean addsRisk() {
        return points > 0;
    }
}