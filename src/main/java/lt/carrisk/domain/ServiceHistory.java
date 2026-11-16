package lt.carrisk.domain;

public enum ServiceHistory {
    FULL("Pilna"),
    PARTIAL("Dalinė"),
    NONE("Nėra");

    private final String label;

    ServiceHistory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}