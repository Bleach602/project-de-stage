package IFFPO_Web_Platform.notification.controller;

import IFFPO_Web_Platform.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller @RequiredArgsConstructor
public class NotificationPageController {


    private final NotificationService service;

    @GetMapping("/dashboard/notifications")

    @PreAuthorize("hasAuthority('PERM_GESTION_CANDIDATURE')")

    public String admin(Authentication auth, Model model) {

        model.addAttribute("page", service.getNotifications(auth.getName(), 0, 30));

        model.addAttribute("pageTitle", "Notifications");

        return "notifications/admin";
    }
}
