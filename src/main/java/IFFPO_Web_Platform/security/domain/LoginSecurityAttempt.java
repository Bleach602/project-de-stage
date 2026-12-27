package IFFPO_Web_Platform.security.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "login_security_attempts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_login_security_scope_hash",
                columnNames = {"scope_type", "subject_hash"}))
public class LoginSecurityAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "scope_type", nullable = false, length = 10)
    private String scopeType;

    @Column(name = "subject_hash", nullable = false, length = 64)
    private String subjectHash;

    @Column(name = "failure_count", nullable = false)
    private int failureCount;

    @Column(name = "window_started_at", nullable = false)
    private LocalDateTime windowStartedAt;

    @Column(name = "blocked_until")
    private LocalDateTime blockedUntil;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected LoginSecurityAttempt() {
    }
}
