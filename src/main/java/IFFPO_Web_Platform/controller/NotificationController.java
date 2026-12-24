package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.dto.NotificationDTO;
import IFFPO_Web_Platform.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    @ResponseBody
    public List<NotificationDTO> lister(Authentication authentication) {
        return notificationService.getNotifications(authentication.getName());
    }

    @GetMapping("/page")
    @ResponseBody
    public org.springframework.data.domain.Page<NotificationDTO> page(@RequestParam(defaultValue="0") int page, Authentication auth) {
        return notificationService.getNotifications(auth.getName(), page, 30);
    }
    @PostMapping("/delete-all")
    public String supprimerToutes(Authentication auth, HttpServletRequest request) {
        notificationService.supprimerToutes(auth.getName());
        return redirectBack(request);
    }
    @GetMapping("/count")
    @ResponseBody
    public long compter(Authentication authentication) {
        return notificationService.countNouvelles(authentication.getName());
    }

    @PostMapping("/{id}/read")
    public String marquerLue(@PathVariable Long id, Authentication authentication,
                             HttpServletRequest request) {
        notificationService.marquerLue(id, authentication.getName());
        return redirectBack(request);
    }

    @PostMapping("/read-all")
    public String marquerToutesLues(Authentication authentication, HttpServletRequest request) {
        notificationService.marquerToutesLues(authentication.getName());
        return redirectBack(request);
    }

    @PostMapping("/{id}/delete")
    public String supprimer(@PathVariable Long id, Authentication authentication,
                            HttpServletRequest request) {
        notificationService.supprimer(id, authentication.getName());
        return redirectBack(request);
    }

    private String redirectBack(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            try {
                URI uri = URI.create(referer);
                String path = uri.getRawPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return "redirect:" + path + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
                }
            } catch (IllegalArgumentException ignored) {
                // Repli sur la page d'accueil si le Referer est invalide.
            }
        }
        return "redirect:/";
    }
}
