package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.implementation.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;

import java.net.InetAddress;

/**
 * Outil de dépannage strictement réservé au profil dev et à une connexion locale.
 * Cette classe n'est pas chargée en production.
 */
@Controller
@Profile("dev")
public class DevLoginSecurityController {

    private final LoginAttemptService loginAttemptService;

    public DevLoginSecurityController(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @PostMapping("/login/dev-unlock")
    public String debloquerTentativesLocales(HttpServletRequest request) {
        if (!estAdresseLocale(request.getRemoteAddr())) {
            return "redirect:/login?error=identifiants_invalides";
        }

        loginAttemptService.reinitialiserToutesLesTentatives();
        return "redirect:/login?devUnlocked=true";
    }

    private boolean estAdresseLocale(String adresse) {
        try {
            return adresse != null && InetAddress.getByName(adresse).isLoopbackAddress();
        } catch (Exception ignored) {
            return false;
        }
    }
}
