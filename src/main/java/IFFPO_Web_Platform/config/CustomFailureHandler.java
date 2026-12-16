package IFFPO_Web_Platform.config;

import IFFPO_Web_Platform.service.implementation.LoginAttemptService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomFailureHandler implements AuthenticationFailureHandler {

    private final LoginAttemptService loginAttemptService;

    public CustomFailureHandler(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException, ServletException {

        /*
         * Spring Security masque normalement UsernameNotFoundException en
         * BadCredentialsException. On ne compte que les mauvais identifiants :
         * une panne technique ou un compte déjà bloqué ne doit pas incrémenter.
         */
        if (exception instanceof BadCredentialsException) {
            loginAttemptService.enregistrerEchec(request.getParameter("username"));
        }

        // Même réponse pour compte inconnu, inactif, bloqué ou mot de passe erroné.
        // Cela évite de révéler l'existence ou l'état d'un compte.
        response.sendRedirect("/login?error=identifiants_invalides");
    }
}