package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {
    private final NotificationService notificationService;

    @ModelAttribute
    public void notificationCounts(Authentication authentication, Model model, HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/dashboard") && !uri.startsWith("/candidat")) return;
        long count = 0L;
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            count = notificationService.countNouvelles(authentication.getName());
        }
        boolean access = authentication != null && authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().startsWith("PERM_"));
        model.addAttribute("notificationAccess", access);
        model.addAttribute("notificationsCount", count);
        model.addAttribute("nombreNotifications", count);
    }
}
