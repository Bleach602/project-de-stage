package IFFPO_Web_Platform.common.web.advice;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import IFFPO_Web_Platform.security.config.CustomUserDetails;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributesAdvice {

    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /**
     * Réutilise l'utilisateur déjà chargé par Spring Security lors de l'authentification.
     * Évite une nouvelle requête SQL findByEmail à chaque affichage de page.
     */
    @ModelAttribute("currentUser")
    public Utilisateur currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails userDetails) {
            return userDetails.getUtilisateur();
        }

        return null;
    }
}
