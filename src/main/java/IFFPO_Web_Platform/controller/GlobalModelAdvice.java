package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.AdminNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.security.core.Authentication;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

    private final AdminNotificationService adminNotificationService;

    @ModelAttribute("notificationsCount")
    public long notificationsCount(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return 0L;
        }

        boolean peutGererCandidatures = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "PERM_GESTION_CANDIDATURE".equals(authority.getAuthority()));

        return peutGererCandidatures
                ? adminNotificationService.countNouvelles()
                : 0L;
    }
}
