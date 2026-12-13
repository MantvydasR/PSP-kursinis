package lt.carrisk.config;

import lt.carrisk.repository.EvaluationRepository;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.service.ReportGenerator;
import lt.carrisk.service.RiskEngineProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public CarEvaluationService carEvaluationService(RiskEngineProvider engineProvider,
                                                     EvaluationRepository repository,
                                                     Clock clock) {
        return new CarEvaluationService(engineProvider, repository, clock);
    }

    @Bean
    public ReportGenerator reportGenerator() {
        return new ReportGenerator();
    }
}
