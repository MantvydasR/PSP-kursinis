package lt.carrisk.domain;

public enum DefectSeverity {
    MINOR(1, "Smulkus", "važiuoti netrukdo"),
    MODERATE(2, "Vidutinis", "reikės remonto artimiausiu metu"),
    CRITICAL(3, "Kritinis", "automobilis nevažiuoja arba nesaugus");

    private final int level;
    private final String label;
    private final String description;

    DefectSeverity(int level, String label, String description) {
        this.level = level;
        this.label = label;
        this.description = description;
    }

    public int level() {
        return level;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public static DefectSeverity fromLevel(int level) {
        for (DefectSeverity severity : values()) {
            if (severity.level == level) {
                return severity;
            }
        }
        throw new IllegalArgumentException("Netinkamas defekto rimtumas: " + level);
    }
}