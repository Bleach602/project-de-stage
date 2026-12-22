package IFFPO_Web_Platform.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
@Controller @RequestMapping("/dashboard")
public class AdminOperationsController {
 @GetMapping("/audit") @PreAuthorize("hasAuthority('PERM_CONSULTER_AUDIT')")
 public String audit(@RequestParam(required=false) String recherche,@RequestParam(required=false) String typeAction,Model model){
  model.addAttribute("pageTitle","Journal d'audit");model.addAttribute("recherche",recherche);model.addAttribute("typeAction",typeAction);
  model.addAttribute("auditEvents",List.of());model.addAttribute("totalAuditEvents",0);model.addAttribute("auditActorsCount",0);
  return "admin/audit/index";
 }
 @GetMapping("/parametres") @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
 public String configuration(Model model){model.addAttribute("pageTitle","Configuration système");model.addAttribute("backupHistory",List.of());model.addAttribute("lastBackupAt",null);model.addAttribute("lastBackupName",null);return "admin/configuration/index";}
}