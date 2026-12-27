package IFFPO_Web_Platform.security.config;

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

        // Les mauvais identifiants sont comptés sans révéler si le compte existe.
        if (exception instanceof BadCredentialsException) {
            request.getSession(true).setAttribute(
                    "LOGIN_ATTEMPT_IDENTIFIER", request.getParameter("username"));
            loginAttemptService.enregistrerEchec(
                    request.getParameter("username"), request.getRemoteAddr());
        } else {
            // Les comptes inactifs ou bloqués ne sont pas modifiés,
            // mais leur tentative contribue à la limite indépendante par IP.
            loginAttemptService.enregistrerEchecIp(request.getRemoteAddr());
        }

        response.sendRedirect(request.getContextPath()
                + "/login?error=identifiants_invalides");
    }
}
