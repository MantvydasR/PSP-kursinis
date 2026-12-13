package lt.carrisk.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AppUserRepository userRepository;
    private final AuthTokenRepository tokenRepository;
    private final Clock clock;
    private final long tokenTtlMinutes;

    public AuthService(AppUserRepository userRepository,
                       AuthTokenRepository tokenRepository,
                       Clock clock,
                       @Value("${app.token-ttl-minutes}") long tokenTtlMinutes) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.clock = clock;
        this.tokenTtlMinutes = tokenTtlMinutes;
    }

    public AuthToken login(String username, String password) {
        AppUser user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !PasswordUtils.check(password, user.getPasswordHash())) {
            throw new UnauthorizedException("Neteisingas naudotojo vardas arba slaptažodis");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        AuthToken token = new AuthToken(UUID.randomUUID().toString(), user, now, now.plusMinutes(tokenTtlMinutes));
        return tokenRepository.save(token);
    }

    public CurrentUser authenticate(String authorizationHeader) {
        return CurrentUser.of(findValidToken(authorizationHeader).getUser());
    }

    public void logout(String authorizationHeader) {
        tokenRepository.delete(findValidToken(authorizationHeader));
    }

    private AuthToken findValidToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            throw new UnauthorizedException("Reikia prisijungti (trūksta antraštės Authorization: Bearer <tokenas>)");
        }
        String value = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        AuthToken token = tokenRepository.findById(value)
                .orElseThrow(() -> new UnauthorizedException("Tokenas nerastas – prisijunkite iš naujo"));
        if (token.getExpiresAt().isBefore(LocalDateTime.now(clock))) {
            tokenRepository.delete(token);
            throw new UnauthorizedException("Tokeno galiojimas baigėsi – prisijunkite iš naujo");
        }
        return token;
    }
}
