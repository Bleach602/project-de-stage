package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.dto.InscriptionDTO;
import IFFPO_Web_Platform.service.AuthService;
import IFFPO_Web_Platform.service.implementation.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final AuthService authService;
    private final LoginAttemptService loginAttemptService;
    private final boolean loginSecurityDevMode;

    public AuthController(
            AuthService authService,
            LoginAttemptService loginAttemptService,
            @Value("${app.security.login.dev-unlock-enabled:false}") boolean loginSecurityDevMode
    ) {
        this.authService = authService;
        this.loginAttemptService = loginAttemptService;
        this.loginSecurityDevMode = loginSecurityDevMode;
    }

    @GetMapping("/inscription")
    public String showLoginRegister(Model model, HttpServletRequest request) {
        model.addAttribute("inscrireDTO", new InscriptionDTO());
        String identifiant = null;
        if (request.getSession(false) != null) {
            Object dernierIdentifiant = request.getSession(false).getAttribute("LOGIN_ATTEMPT_IDENTIFIER");
            if (dernierIdentifiant instanceof String valeur) identifiant = valeur;
        }
        long secondesIp = loginAttemptService.getTempsRestantBlocageIp(request.getRemoteAddr());
        long secondesCompte = loginAttemptService.getTempsRestantBlocageCompte(identifiant);
        long secondesRestantes = Math.max(secondesIp, secondesCompte);
        model.addAttribute("tempsBlocageIpSecondes", secondesRestantes);
        model.addAttribute("tempsBlocageAffichage",
                String.format("%02d:%02d", secondesRestantes / 60, secondesRestantes % 60));
        model.addAttribute("connexionIpBloquee", secondesRestantes > 0);
        model.addAttribute("loginSecurityDevMode", loginSecurityDevMode);
        return "auth/login_register";
    }

    @PostMapping("/inscription/etape1")
    public String register(@Valid @ModelAttribute("inscrireDTO") InscriptionDTO dto,
                           BindingResult bindingResult, Model model) {

        if (bindingResult.hasErrors()){
            return "auth/login_register";
        }

        try {

            authService.inscrire(dto);
            return "successPage";

        } catch (Exception e) {
            model.addAttribute("Erreur", e.getMessage());
            return "auth/login_register";
        }
    }

    @GetMapping("/login")
    public String backLoginRegister(Model model, HttpServletRequest request) {
        model.addAttribute("inscrireDTO", new InscriptionDTO());
        String identifiant = null;
        if (request.getSession(false) != null) {
            Object dernierIdentifiant = request.getSession(false).getAttribute("LOGIN_ATTEMPT_IDENTIFIER");
            if (dernierIdentifiant instanceof String valeur) identifiant = valeur;
        }
        long secondesIp = loginAttemptService.getTempsRestantBlocageIp(request.getRemoteAddr());
        long secondesCompte = loginAttemptService.getTempsRestantBlocageCompte(identifiant);
        long secondesRestantes = Math.max(secondesIp, secondesCompte);
        model.addAttribute("tempsBlocageIpSecondes", secondesRestantes);
        model.addAttribute("tempsBlocageAffichage",
                String.format("%02d:%02d", secondesRestantes / 60, secondesRestantes % 60));
        model.addAttribute("connexionIpBloquee", secondesRestantes > 0);
        model.addAttribute("loginSecurityDevMode", loginSecurityDevMode);
        return "auth/login_register";
    }
}
