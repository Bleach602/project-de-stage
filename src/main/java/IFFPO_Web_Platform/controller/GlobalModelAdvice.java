package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {
    private static final String PERMISSION_NOTIFICATIONS_CANDIDATURE = "PERM_GESTION_CANDIDATURE";
    private final NotificationService notificationService;

    @Value("${seo.site-url:https://ifp-perle.com}")
    private String seoSiteUrl;

    @ModelAttribute
    public void notificationCounts(Authentication authentication, Model model, HttpServletRequest request) {
        model.addAttribute("seoSiteUrl", seoSiteUrl.replaceAll("/+$", ""));
        String uri = request.getRequestURI();
        boolean espaceCandidat = uri.startsWith("/candidat");
        boolean espaceAdministration = uri.startsWith("/dashboard") || uri.startsWith("/admin/dashboard");
        if (!espaceCandidat && !espaceAdministration) return;

        boolean authenticated = authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal());
        boolean access = authenticated && espaceAdministration
                && authentication.getAuthorities().stream()
                .anyMatch(a -> PERMISSION_NOTIFICATIONS_CANDIDATURE.equals(a.getAuthority()));

        long count = authenticated && (espaceCandidat || access)
                ? notificationService.countNouvelles(authentication.getName()) : 0L;

        model.addAttribute("notificationAccess", access);
        model.addAttribute("notificationsCount", count);
        model.addAttribute("nombreNotifications", count);
    }
}
