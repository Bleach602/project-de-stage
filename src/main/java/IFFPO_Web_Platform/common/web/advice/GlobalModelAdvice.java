package IFFPO_Web_Platform.common.web.advice;

import IFFPO_Web_Platform.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {
    private static final String PERMISSION_NOTIFICATIONS_CANDIDATURE = "PERM_GESTION_CANDIDATURE";
    private final NotificationService notificationService;

    @ModelAttribute
    public void notificationCounts(Authentication authentication, Model model, HttpServletRequest request) {
        model.addAttribute("seoSiteUrl", getPublicBaseUrl(request));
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

    private String getPublicBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (standardPort ? "" : ":" + port);
    }
}
