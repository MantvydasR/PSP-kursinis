package lt.carrisk.tenant;

import lt.carrisk.domain.RiskLevel;
import lt.carrisk.rules.AgeRule;
import lt.carrisk.rules.MileagePerYearRule;
import lt.carrisk.rules.MileageRule;

import java.util.ArrayList;
import java.util.List;

public record TenantSettings(
        int highMileageKm,
        int veryHighMileageKm,
        int maxCarAgeYears,
        int mediumRiskFrom,
        int highRiskFrom,
        int expectedKmPerYear,
        int highKmPerYear
) {

    public static final TenantSettings DEFAULT = new TenantSettings(
            MileageRule.HIGH_MILEAGE_KM,
            MileageRule.VERY_HIGH_MILEAGE_KM,
            AgeRule.AGE_LIMIT_YEARS,
            RiskLevel.MEDIUM_THRESHOLD,
            RiskLevel.HIGH_THRESHOLD,
            MileagePerYearRule.EXPECTED_KM_PER_YEAR,
            MileagePerYearRule.HIGH_KM_PER_YEAR);

    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (highMileageKm <= 0) {
            errors.add("Didelės ridos riba turi būti teigiama");
        }
        if (veryHighMileageKm <= highMileageKm) {
            errors.add("Labai didelės ridos riba turi būti didesnė už didelės ridos ribą");
        }
        if (maxCarAgeYears <= 0) {
            errors.add("Amžiaus riba turi būti teigiama");
        }
        if (mediumRiskFrom <= 0) {
            errors.add("Vidutinės rizikos riba turi būti teigiama");
        }
        if (highRiskFrom <= mediumRiskFrom) {
            errors.add("Aukštos rizikos riba turi būti didesnė už vidutinės rizikos ribą");
        }
        if (expectedKmPerYear <= 0) {
            errors.add("Vidutinė metinė rida turi būti teigiama");
        }
        if (highKmPerYear <= expectedKmPerYear) {
            errors.add("Intensyvaus naudojimo riba turi būti didesnė už vidutinę metinę ridą");
        }
        return errors;
    }
}
