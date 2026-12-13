package lt.carrisk.config;

import lt.carrisk.auth.AppUser;
import lt.carrisk.auth.AppUserRepository;
import lt.carrisk.auth.PasswordUtils;
import lt.carrisk.auth.Role;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.tenant.Organization;
import lt.carrisk.tenant.OrganizationRepository;
import lt.carrisk.tenant.Tenant;
import lt.carrisk.tenant.TenantRegistry;
import lt.carrisk.tenant.TenantSettings;
import lt.carrisk.ui.SampleDataLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final OrganizationRepository organizationRepository;
    private final AppUserRepository userRepository;
    private final CarEvaluationService evaluationService;
    private final boolean seedDemoData;

    public DataSeeder(OrganizationRepository organizationRepository,
                      AppUserRepository userRepository,
                      CarEvaluationService evaluationService,
                      @Value("${app.seed-demo-data}") boolean seedDemoData) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.evaluationService = evaluationService;
        this.seedDemoData = seedDemoData;
    }

    @Override
    public void run(String... args) {
        if (!seedDemoData || organizationRepository.count() > 0) {
            return;
        }
        for (Tenant tenant : TenantRegistry.all()) {
            organizationRepository.save(new Organization(tenant.id().value(), tenant.name(), TenantSettings.DEFAULT));
        }
        Organization kaunas = organizationRepository.findById(TenantRegistry.KAUNO_AUTO_PATIKRA.id().value()).orElseThrow();
        Organization vilnius = organizationRepository.findById(TenantRegistry.VILNIAUS_PIRKEJU_CENTRAS.id().value()).orElseThrow();

        createUser("kaunas.admin", "admin123", "Kauno administratorius", Role.ADMIN, kaunas);
        createUser("kaunas.vertintojas", "vert123", "Kauno vertintojas", Role.EVALUATOR, kaunas);
        createUser("vilnius.admin", "admin123", "Vilniaus administratorius", Role.ADMIN, vilnius);
        createUser("vilnius.vertintojas", "vert123", "Vilniaus vertintojas", Role.EVALUATOR, vilnius);

        SampleDataLoader.load(evaluationService);
        log.info("Įkelti pavyzdiniai duomenys: 2 organizacijos, 4 naudotojai, 3 vertinimai");
    }

    private void createUser(String username, String password, String fullName, Role role, Organization organization) {
        userRepository.save(new AppUser(username, PasswordUtils.hash(password), fullName, role, organization));
    }
}
