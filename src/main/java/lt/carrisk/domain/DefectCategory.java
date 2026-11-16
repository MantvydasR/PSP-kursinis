package lt.carrisk.domain;

public enum DefectCategory {
    ENGINE("Variklis", 3),
    TRANSMISSION("Pavarų dėžė / sankaba", 3),
    SUSPENSION("Važiuoklė / pakaba", 2),
    BRAKES("Stabdžiai", 2),
    ELECTRICS("Elektronika", 1),
    BODY("Kebulas", 1);

    private final String label;
    private final int repairCostWeight;

    DefectCategory(String label, int repairCostWeight) {
        this.label = label;
        this.repairCostWeight = repairCostWeight;
    }

    public String label() {
        return label;
    }

    public int repairCostWeight() {
        return repairCostWeight;
    }
}