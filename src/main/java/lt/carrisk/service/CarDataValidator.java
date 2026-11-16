package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.InvalidCarDataException;

import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class CarDataValidator {

    private static final int OLDEST_ALLOWED_YEAR = 1950;

    private final Clock clock;

    public CarDataValidator(Clock clock) {
        this.clock = clock;
    }

    public void validate(Car car) {
        List<String> errors = new ArrayList<>();

        if (isBlank(car.make())) {
            errors.add("Markė yra privaloma");
        }
        if (isBlank(car.model())) {
            errors.add("Modelis yra privalomas");
        }

        int currentYear = Year.now(clock).getValue();
        if (car.year() == null) {
            errors.add("Pagaminimo metai yra privalomi");
        } else if (car.year() < OLDEST_ALLOWED_YEAR || car.year() > currentYear) {
            errors.add("Pagaminimo metai turi būti tarp " + OLDEST_ALLOWED_YEAR + " ir " + currentYear);
        }

        if (car.mileageKm() == null || car.mileageKm() < 0) {
            errors.add("Rida yra privaloma ir negali būti neigiama");
        }
        if (car.priceEur() == null || car.priceEur() <= 0) {
            errors.add("Kaina yra privaloma ir turi būti teigiama");
        }
        if (car.serviceHistory() == null) {
            errors.add("Serviso istorijos būklė yra privaloma");
        }
        if (hasDuplicateDefectCategories(car)) {
            errors.add("Kiekviena defekto kategorija gali būti nurodyta tik vieną kartą");
        }

        if (!errors.isEmpty()) {
            throw new InvalidCarDataException(errors);
        }
    }

    private static boolean hasDuplicateDefectCategories(Car car) {
        long distinctCategories = car.defects().stream()
                .map(Defect::category)
                .distinct()
                .count();
        return distinctCategories < car.defects().size();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}