package IFFPO_Web_Platform.security.config;

import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.security.service.LoginAttemptService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomSuccessHandler implements AuthenticationSuccessHandler {

    private final LoginAttemptService loginAttemptService;

    public CustomSuccessHandler(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        CustomUserDetails customUserDetails =
                (CustomUserDetails) authentication.getPrincipal();
        Utilisateur utilisateur = customUserDetails.getUtilisateur();

        loginAttemptService.reinitialiserApresSucces(utilisateur.getEmail());
        if (request.getSession(false) != null) {
            request.getSession(false).removeAttribute("LOGIN_ATTEMPT_IDENTIFIER");
        }

        if ("ROLE_CANDIDAT".equals(utilisateur.getRole().getIntitule())) {
            response.sendRedirect(request.getContextPath() + "/candidat/dashboard");
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
        }
    }
}
