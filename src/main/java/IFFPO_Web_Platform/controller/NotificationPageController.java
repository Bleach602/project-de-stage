package IFFPO_Web_Platform.controller;
import IFFPO_Web_Platform.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
@Controller @RequiredArgsConstructor
public class NotificationPageController {
 private final NotificationService service;
 @GetMapping("/dashboard/notifications")
 public String admin(Authentication auth, Model model) {
  if(auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().startsWith("PERM_"))) throw new org.springframework.security.access.AccessDeniedException("Accès refusé");
  fill(auth,model); return "notifications/admin";
 }
 @GetMapping("/candidat/notifications")
 public String candidat(Authentication auth, Model model) { fill(auth,model); return "notifications/candidat"; }
 private void fill(Authentication auth, Model model) { model.addAttribute("page",service.getNotifications(auth.getName(),0,30)); model.addAttribute("pageTitle","Notifications"); }
}