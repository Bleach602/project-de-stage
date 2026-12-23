package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.implementation.AuditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/dashboard")
public class AdminOperationsController {
    private final AuditService auditService;

    public AdminOperationsController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAuthority('PERM_CONSULTER_AUDIT')")
    public String audit(@RequestParam(required = false) String recherche,
                        @RequestParam(required = false) String typeAction,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
                        Model model) {
        model.addAttribute("pageTitle", "Journal d'audit");
        model.addAttribute("recherche", recherche);
        model.addAttribute("typeAction", typeAction);
        model.addAttribute("dateDebut", dateDebut);
        model.addAttribute("dateFin", dateFin);
        model.addAttribute("auditEvents", auditService.rechercher(recherche, typeAction, dateDebut, dateFin));
        model.addAttribute("totalAuditEvents", auditService.compter());
        model.addAttribute("auditActorsCount", auditService.compterActeurs());
        model.addAttribute("lastAuditEvent", auditService.derniereActivite());
        return "admin/audit/index";
    }

    @GetMapping("/parametres")
    @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
    public String configuration(Model model) {
        model.addAttribute("pageTitle", "Sauvegardes système");
        model.addAttribute("backupHistory", java.util.List.of());
        model.addAttribute("lastBackupAt", null);
        model.addAttribute("lastBackupName", null);
        return "admin/configuration/index";
    }
}