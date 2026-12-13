package lt.carrisk.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "auth_token")
public class AuthToken {

    @Id
    private String token;

    @ManyToOne(optional = false)
    private AppUser user;

    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    public AuthToken(String token, AppUser user, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.token = token;
        this.user = user;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }
}
