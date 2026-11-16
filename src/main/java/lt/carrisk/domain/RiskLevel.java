package lt.carrisk.domain;

public enum RiskLevel {
    LOW("Žema"),
    MEDIUM("Vidutinė"),
    HIGH("Aukšta");

    private static final int MEDIUM_THRESHOLD = 7;
    private static final int HIGH_THRESHOLD = 13;

    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RiskLevel fromScore(int score) {
        if (score >= HIGH_THRESHOLD) {
            return HIGH;
        }
        if (score >= MEDIUM_THRESHOLD) {
            return MEDIUM;
        }
        return LOW;
    }
}