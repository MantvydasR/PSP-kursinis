package lt.carrisk.api;

import lt.carrisk.quality.CorrectnessDataset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;

@TestConfiguration
public class TestClockConfig {

    @Bean
    @Primary
    public Clock fixedTestClock() {
        return CorrectnessDataset.FIXED_CLOCK;
    }
}
