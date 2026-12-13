package lt.carrisk.domain;

public enum RiskLevel {
    LOW("Žema"),
    MEDIUM("Vidutinė"),
    HIGH("Aukšta");

    public static final int MEDIUM_THRESHOLD = 7;
    public static final int HIGH_THRESHOLD = 13;

    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RiskLevel fromScore(int score) {
        return fromScore(score, MEDIUM_THRESHOLD, HIGH_THRESHOLD);
    }

    public static RiskLevel fromScore(int score, int mediumFrom, int highFrom) {
        if (score >= highFrom) {
            return HIGH;
        }
        if (score >= mediumFrom) {
            return MEDIUM;
        }
        return LOW;
    }
}
