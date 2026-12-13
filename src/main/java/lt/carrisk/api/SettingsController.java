package lt.carrisk.api;

import lt.carrisk.api.ApiDtos.SettingsResponse;
import lt.carrisk.auth.AuthService;
import lt.carrisk.auth.CurrentUser;
import lt.carrisk.auth.Role;
import lt.carrisk.tenant.TenantSettings;
import lt.carrisk.tenant.TenantSettingsService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final AuthService authService;
    private final TenantSettingsService settingsService;

    public SettingsController(AuthService authService, TenantSettingsService settingsService) {
        this.authService = authService;
        this.settingsService = settingsService;
    }

    @GetMapping
    public SettingsResponse get(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        CurrentUser user = authService.authenticate(authorization);
        return response(user, settingsService.getSettings(user.tenantId()));
    }

    @PutMapping
    public SettingsResponse update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody TenantSettings newSettings) {
        CurrentUser user = authService.authenticate(authorization);
        user.requireRole(Role.ADMIN);
        return response(user, settingsService.updateSettings(user.tenantId(), newSettings));
    }

    private static SettingsResponse response(CurrentUser user, TenantSettings settings) {
        return new SettingsResponse(user.tenantId().value(), user.organizationName(), settings, TenantSettings.DEFAULT);
    }
}
