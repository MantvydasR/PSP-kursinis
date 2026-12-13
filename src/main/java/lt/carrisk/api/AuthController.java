package lt.carrisk.api;

import lt.carrisk.api.ApiDtos.LoginRequest;
import lt.carrisk.api.ApiDtos.LoginResponse;
import lt.carrisk.api.ApiDtos.MeResponse;
import lt.carrisk.api.ApiDtos.UserInfo;
import lt.carrisk.auth.AuthService;
import lt.carrisk.auth.AuthToken;
import lt.carrisk.auth.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final String instanceName;

    public AuthController(AuthService authService, @Value("${app.instance-name}") String instanceName) {
        this.authService = authService;
        this.instanceName = instanceName;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        AuthToken token = authService.login(request.username(), request.password());
        CurrentUser user = CurrentUser.of(token.getUser());
        return new LoginResponse(token.getToken(), token.getExpiresAt(), UserInfo.from(user), instanceName);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public MeResponse me(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        CurrentUser user = authService.authenticate(authorization);
        return new MeResponse(UserInfo.from(user), instanceName);
    }
}
