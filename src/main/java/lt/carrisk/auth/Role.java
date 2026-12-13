package lt.carrisk.auth;

public enum Role {
    ADMIN("Administratorius"),
    EVALUATOR("Vertintojas");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
