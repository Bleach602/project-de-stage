package IFFPO_Web_Platform.security.filter;

import IFFPO_Web_Platform.service.implementation.LoginAttemptService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginThrottleFilter extends OncePerRequestFilter {

    private final LoginAttemptService loginAttemptService;

    public LoginThrottleFilter(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        boolean loginSubmission = "POST".equalsIgnoreCase(request.getMethod())
                && (request.getContextPath() + "/login").equals(request.getRequestURI());

        if (!loginSubmission) {
            filterChain.doFilter(request, response);
            return;
        }

        String identifiant = request.getParameter("username");
        String adresseIp = request.getRemoteAddr();

        // Un blocage IP actif interdit toute nouvelle authentification depuis cette IP.
        if (loginAttemptService.estIpEnAttente(adresseIp)) {
            redirigerVersConnexion(request, response);
            return;
        }

        // Un compte bloqué reste protégé, mais chaque nouvelle soumission
        // contribue au compteur IP indépendant (limite de 5 échecs / 15 min).
        if (loginAttemptService.estCompteEnAttente(identifiant)) {
            loginAttemptService.enregistrerEchecIp(adresseIp);
            redirigerVersConnexion(request, response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void redirigerVersConnexion(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        response.sendRedirect(request.getContextPath()
                + "/login?error=identifiants_invalides");
    }
}
