package lt.carrisk.domain;

import java.util.List;

public record Car(
        String make,
        String model,
        Integer year,
        Integer mileageKm,
        Double priceEur,
        ServiceHistory serviceHistory,
        List<Defect> defects
) {
    public Car {
        defects = defects == null ? List.of() : List.copyOf(defects);
    }

    public String displayName() {
        return make + " " + model + " (" + year + ")";
    }
}