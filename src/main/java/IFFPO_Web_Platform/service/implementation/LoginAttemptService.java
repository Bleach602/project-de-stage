package IFFPO_Web_Platform.service.implementation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class LoginAttemptService {

    private static final String ACCOUNT = "ACCOUNT";
    private static final String IP = "IP";
    private static final int IP_MAX_FAILURES = 5;

    private final JdbcTemplate jdbcTemplate;
    private final byte[] hmacSecret;

    public LoginAttemptService(
            JdbcTemplate jdbcTemplate,
            @Value("${app.security.login.hmac-secret}") String hmacSecret
    ) {
        this.jdbcTemplate = jdbcTemplate;
        if (!StringUtils.hasText(hmacSecret) || hmacSecret.length() < 32) {
            throw new IllegalStateException(
                    "LOGIN_SECURITY_HMAC_SECRET doit contenir au moins 32 caractères."
            );
        }
        this.hmacSecret = hmacSecret.getBytes(StandardCharsets.UTF_8);
    }

    @Transactional
    public void enregistrerEchec(String identifiant, String adresseIp) {
        LocalDateTime now = LocalDateTime.now();

        // Nettoyage opportuniste : les anciennes empreintes ne sont plus utiles.
        jdbcTemplate.update(
                "DELETE FROM login_security_attempts WHERE updated_at < ?",
                now.minusDays(30)
        );

        if (StringUtils.hasText(identifiant)) {
            enregistrerEchec(ACCOUNT, hacher("account:" + identifiant.trim().toLowerCase(Locale.ROOT)),
                    now, now.minusHours(24));
        }

        if (StringUtils.hasText(adresseIp)) {
            enregistrerEchec(IP, hacher("ip:" + adresseIp.trim()),
                    now, now.minusMinutes(15));
        }
    }

    private void enregistrerEchec(
            String scope, String hash, LocalDateTime now, LocalDateTime resetBefore
    ) {
        jdbcTemplate.update("""
                INSERT INTO login_security_attempts
                    (scope_type, subject_hash, failure_count,
                     window_started_at, blocked_until, updated_at)
                VALUES (
                    ?, ?, 1, ?,
                    CASE WHEN ? = 'ACCOUNT'
                         THEN ? + INTERVAL '15 seconds'
                         ELSE NULL END,
                    ?
                )
                ON CONFLICT (scope_type, subject_hash)
                DO UPDATE SET
                    failure_count = CASE
                        WHEN login_security_attempts.window_started_at < ? THEN 1
                        ELSE login_security_attempts.failure_count + 1
                    END,
                    window_started_at = CASE
                        WHEN login_security_attempts.window_started_at < ? THEN ?
                        ELSE login_security_attempts.window_started_at
                    END,
                    blocked_until = CASE
                        WHEN EXCLUDED.scope_type = 'ACCOUNT' THEN
                            CASE
                                WHEN login_security_attempts.window_started_at < ? THEN
                                    ? + INTERVAL '15 seconds'
                                ELSE
                                    ? + CASE login_security_attempts.failure_count + 1
                                        WHEN 2 THEN INTERVAL '30 seconds'
                                        WHEN 3 THEN INTERVAL '1 minute'
                                        WHEN 4 THEN INTERVAL '5 minutes'
                                        ELSE INTERVAL '15 minutes'
                                    END
                            END
                        WHEN EXCLUDED.scope_type = 'IP'
                             AND login_security_attempts.window_started_at < ?
                            THEN NULL
                        WHEN EXCLUDED.scope_type = 'IP'
                             AND login_security_attempts.failure_count + 1 >= ?
                            THEN ? + INTERVAL '5 minutes'
                        ELSE login_security_attempts.blocked_until
                    END,
                    updated_at = ?
                """,
                scope, hash, now, scope, now, now,
                resetBefore, resetBefore, now,
                resetBefore, now, now,
                resetBefore, IP_MAX_FAILURES, now, now
        );
    }

    @Transactional
    public void enregistrerEchecIp(String adresseIp) {
        if (!StringUtils.hasText(adresseIp)) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        enregistrerEchec(IP, hacher("ip:" + adresseIp.trim()), now, now.minusMinutes(15));
    }

    /**
     * Vérifie le verrouillage du compte uniquement.
     * Le filtre utilise cette méthode séparément du verrouillage IP afin
     * qu'une tentative sur un compte déjà bloqué puisse encore alimenter
     * le compteur IP indépendant.
     */
    @Transactional(readOnly = true)
    public boolean estCompteEnAttente(String identifiant) {
        if (!StringUtils.hasText(identifiant)) {
            return false;
        }
        return estBloque(
                ACCOUNT,
                hacher("account:" + identifiant.trim().toLowerCase(Locale.ROOT)),
                LocalDateTime.now()
        );
    }

    @Transactional(readOnly = true)
    public boolean estEnAttente(String identifiant, String adresseIp) {
        return estCompteEnAttente(identifiant) || estIpEnAttente(adresseIp);
    }

    /** Temps restant du blocage IP actif. */
    @Transactional(readOnly = true)
    public long getTempsRestantBlocageIp(String adresseIp) {
        if (!StringUtils.hasText(adresseIp)) return 0L;
        return getTempsRestant(IP, hacher("ip:" + adresseIp.trim()));
    }

    /** Temps restant du blocage du compte, après un échec d'authentification. */
    @Transactional(readOnly = true)
    public long getTempsRestantBlocageCompte(String identifiant) {
        if (!StringUtils.hasText(identifiant)) return 0L;
        return getTempsRestant(ACCOUNT,
                hacher("account:" + identifiant.trim().toLowerCase(Locale.ROOT)));
    }

    private long getTempsRestant(String scope, String hash) {
        Long secondes = jdbcTemplate.queryForObject("""
                SELECT COALESCE(
                    MAX(CEIL(EXTRACT(EPOCH FROM (blocked_until - CURRENT_TIMESTAMP)))),
                    0
                )::bigint
                FROM login_security_attempts
                WHERE scope_type = ?
                  AND subject_hash = ?
                  AND blocked_until IS NOT NULL
                  AND blocked_until > CURRENT_TIMESTAMP
                """, Long.class, scope, hash);
        return secondes == null ? 0L : Math.max(0L, secondes);
    }

    /** Vérifie uniquement le verrouillage IP pour piloter l'état du bouton de connexion. */
    @Transactional(readOnly = true)
    public boolean estIpEnAttente(String adresseIp) {
        if (!StringUtils.hasText(adresseIp)) {
            return false;
        }
        return estBloque(IP, hacher("ip:" + adresseIp.trim()), LocalDateTime.now());
    }

    private boolean estBloque(String scope, String hash, LocalDateTime now) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM login_security_attempts
                WHERE scope_type = ?
                  AND subject_hash = ?
                  AND blocked_until IS NOT NULL
                  AND blocked_until > ?
                """, Integer.class, scope, hash, now);
        return count != null && count > 0;
    }

    @Transactional
    public void reinitialiserApresSucces(String email) {
        if (!StringUtils.hasText(email)) {
            return;
        }

        jdbcTemplate.update("""
                DELETE FROM login_security_attempts
                WHERE scope_type = ? AND subject_hash = ?
                """, ACCOUNT, hacher("account:" + email.trim().toLowerCase(Locale.ROOT)));
    }

    private String hacher(String valeur) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacSecret, "HmacSHA256"));
            return HexFormat.of().formatHex(
                    mac.doFinal(valeur.getBytes(StandardCharsets.UTF_8))
            );
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Impossible de protéger les identifiants de sécurité.", exception
            );
        }
    }
}
