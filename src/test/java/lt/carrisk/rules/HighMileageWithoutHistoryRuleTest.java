package lt.carrisk.rules;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.ServiceHistory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HighMileageWithoutHistoryRuleTest {

    private final HighMileageWithoutHistoryRule rule = new HighMileageWithoutHistoryRule();

    private static Car car(int mileageKm, ServiceHistory history) {
        return new Car("Testas", "X", 2019, mileageKm, 5_000.0, history, List.of());
    }

    @Test
    void highMileageAndNoHistory_addsTwoPoints() {
        assertEquals(2, rule.evaluate(car(200_001, ServiceHistory.NONE)).points());
    }

    @Test
    void highMileageWithPartialHistory_addsNothing() {
        assertFalse(rule.evaluate(car(250_000, ServiceHistory.PARTIAL)).addsRisk());
    }
}
