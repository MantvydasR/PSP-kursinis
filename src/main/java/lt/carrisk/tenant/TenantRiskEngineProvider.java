package lt.carrisk.tenant;

import lt.carrisk.service.RiskAssessmentService;
import lt.carrisk.service.RiskEngineProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class TenantRiskEngineProvider implements RiskEngineProvider {

    private final TenantSettingsService settingsService;
    private final Clock clock;

    public TenantRiskEngineProvider(TenantSettingsService settingsService, Clock clock) {
        this.settingsService = settingsService;
        this.clock = clock;
    }

    @Override
    public RiskAssessmentService forTenant(TenantId tenant) {
        TenantSettings settings = settingsService.getSettings(tenant);
        return RiskAssessmentService.forSettings(settings, clock);
    }
}
