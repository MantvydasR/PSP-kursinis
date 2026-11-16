package lt.carrisk.rules;

import lt.carrisk.domain.Car;

public class MileageRule implements RiskRule {

    static final int HIGH_MILEAGE_KM = 200_000;
    static final int VERY_HIGH_MILEAGE_KM = 300_000;
    static final int HIGH_MILEAGE_POINTS = 3;
    static final int VERY_HIGH_MILEAGE_POINTS = 5;

    @Override
    public RuleResult evaluate(Car car) {
        int mileage = car.mileageKm();
        if (mileage > VERY_HIGH_MILEAGE_KM) {
            return RuleResult.of(VERY_HIGH_MILEAGE_POINTS,
                    "Labai didelė rida (" + mileage + " km > " + VERY_HIGH_MILEAGE_KM + " km)");
        }
        if (mileage > HIGH_MILEAGE_KM) {
            return RuleResult.of(HIGH_MILEAGE_POINTS,
                    "Didelė rida (" + mileage + " km > " + HIGH_MILEAGE_KM + " km)");
        }
        return RuleResult.noRisk();
    }
}