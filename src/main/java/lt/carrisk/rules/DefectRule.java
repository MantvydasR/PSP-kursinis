package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class DefectRule implements RiskRule {

    static final String CRITICAL_RECOMMENDATION =
            "Yra kritinis defektas: automobiliu nevažiuoti ir nepirkti, kol jis nesutvarkytas";

    @Override
    public RuleResult evaluate(Car car) {
        if (car.defects().isEmpty()) {
            return RuleResult.noRisk();
        }
        int points = car.defects().stream()
                .mapToInt(Defect::riskPoints)
                .sum();
        String reason = "Defektai: " + car.defects().stream()
                .map(Defect::describe)
                .collect(Collectors.joining(", "));

        List<String> recommendations = new ArrayList<>();
        boolean hasCriticalDefect = car.defects().stream().anyMatch(Defect::isCritical);
        if (hasCriticalDefect) {
            recommendations.add(CRITICAL_RECOMMENDATION);
        }
        car.defects().forEach(defect -> recommendations.add(recommendationFor(defect.category())));

        return hasCriticalDefect
                ? RuleResult.critical(points, reason + " – yra kritinis defektas", recommendations)
                : RuleResult.of(points, reason, recommendations);
    }

    static String recommendationFor(DefectCategory category) {
        return switch (category) {
            case ENGINE -> "Atlikite variklio diagnostiką (klaidų kodai, kompresija, tepalo nuotėkiai)";
            case TRANSMISSION -> "Bandomojo važiavimo metu patikrinkite pavarų perjungimą ir sankabą";
            case SUSPENSION -> "Patikrinkite pakabą ir vairo mechanizmą ant keltuvo";
            case BRAKES -> "Patikrinkite stabdžių diskus, trinkeles ir stabdžių skystį";
            case ELECTRICS -> "Nuskaitykite elektronikos klaidų kodus diagnostikos įranga";
            case BODY -> "Įvertinkite kėbulo remonto kainą ir ar automobilis nebuvo po avarijos";
        };
    }
}
