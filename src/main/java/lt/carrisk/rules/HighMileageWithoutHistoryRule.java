package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.ServiceHistory;

import java.util.List;

public class HighMileageWithoutHistoryRule implements RiskRule {

    static final int POINTS = 2;

    private final int highMileageKm;

    public HighMileageWithoutHistoryRule() {
        this(MileageRule.HIGH_MILEAGE_KM);
    }

    public HighMileageWithoutHistoryRule(int highMileageKm) {
        this.highMileageKm = highMileageKm;
    }

    @Override
    public RuleResult evaluate(Car car) {
        boolean highMileage = car.mileageKm() > highMileageKm;
        boolean noHistory = car.serviceHistory() == ServiceHistory.NONE;
        if (highMileage && noHistory) {
            return RuleResult.of(POINTS,
                    "Didelė rida be jokios serviso istorijos – priežiūra nežinoma",
                    List.of("Į kainą įskaičiuokite tepalų, filtrų ir paskirstymo diržo / grandinės keitimą"));
        }
        return RuleResult.noRisk();
    }
}
