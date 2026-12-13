package lt.carrisk.rules;

import lt.carrisk.domain.Car;

import java.util.List;

public class MileageRule implements RiskRule {

    public static final int HIGH_MILEAGE_KM = 200_000;
    public static final int VERY_HIGH_MILEAGE_KM = 300_000;
    static final int HIGH_MILEAGE_POINTS = 3;
    static final int VERY_HIGH_MILEAGE_POINTS = 5;
    static final String RECOMMENDATION =
            "Paprašykite įrodymų, kad keistos susidėvinčios dalys (sankaba, pakaba, paskirstymo diržas / grandinė)";

    private final int highMileageKm;
    private final int veryHighMileageKm;

    public MileageRule() {
        this(HIGH_MILEAGE_KM, VERY_HIGH_MILEAGE_KM);
    }

    public MileageRule(int highMileageKm, int veryHighMileageKm) {
        this.highMileageKm = highMileageKm;
        this.veryHighMileageKm = veryHighMileageKm;
    }

    @Override
    public RuleResult evaluate(Car car) {
        int mileage = car.mileageKm();
        if (mileage > veryHighMileageKm) {
            return RuleResult.of(VERY_HIGH_MILEAGE_POINTS,
                    "Labai didelė rida (" + mileage + " km > " + veryHighMileageKm + " km)",
                    List.of(RECOMMENDATION));
        }
        if (mileage > highMileageKm) {
            return RuleResult.of(HIGH_MILEAGE_POINTS,
                    "Didelė rida (" + mileage + " km > " + highMileageKm + " km)",
                    List.of(RECOMMENDATION));
        }
        return RuleResult.noRisk();
    }
}
