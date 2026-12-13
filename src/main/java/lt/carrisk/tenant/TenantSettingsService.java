package lt.carrisk.tenant;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TenantSettingsService {

    private final OrganizationRepository organizationRepository;

    public TenantSettingsService(OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    public TenantSettings getSettings(TenantId tenant) {
        return findOrganization(tenant).toSettings();
    }

    public TenantSettings updateSettings(TenantId tenant, TenantSettings newSettings) {
        List<String> errors = newSettings.validate();
        if (!errors.isEmpty()) {
            throw new InvalidSettingsException(errors);
        }
        Organization organization = findOrganization(tenant);
        organization.applySettings(newSettings);
        organizationRepository.save(organization);
        return organization.toSettings();
    }

    private Organization findOrganization(TenantId tenant) {
        return organizationRepository.findById(tenant.value())
                .orElseThrow(() -> new IllegalStateException("Organizacija nerasta: " + tenant.value()));
    }
}
