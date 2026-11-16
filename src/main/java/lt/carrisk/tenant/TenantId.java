package lt.carrisk.tenant;

import java.util.Objects;

public record TenantId(String value) {
    public TenantId {
        Objects.requireNonNull(value, "Kliento ID negali būti null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Kliento ID negali būti tuščias");
        }
    }
}