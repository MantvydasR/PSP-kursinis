package lt.carrisk.domain;

import java.util.Objects;

public record Defect(DefectCategory category, DefectSeverity severity) {

    static final int MINOR_DEFECT_POINTS = 1;
    static final int MODERATE_MULTIPLIER = 3;
    static final int CRITICAL_MULTIPLIER = 5;

    public Defect {
        Objects.requireNonNull(category, "Defekto kategorija privaloma");
        Objects.requireNonNull(severity, "Defekto rimtumas privalomas");
    }

    public int riskPoints() {
        return switch (severity) {
            case MINOR -> MINOR_DEFECT_POINTS;
            case MODERATE -> category.repairCostWeight() * MODERATE_MULTIPLIER;
            case CRITICAL -> category.repairCostWeight() * CRITICAL_MULTIPLIER;
        };
    }

    public boolean isCritical() {
        return severity == DefectSeverity.CRITICAL;
    }

    public String describe() {
        return category.label() + " – " + severity.label().toLowerCase() + " (" + riskPoints() + " tšk.)";
    }
}