package IFFPO_Web_Platform.audit.controller;

import IFFPO_Web_Platform.audit.domain.AuditEvent;
import IFFPO_Web_Platform.audit.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/dashboard")
public class AuditController {
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAuthority('PERM_CONSULTER_AUDIT')")
    public String audit(@RequestParam(required = false) String recherche,
                        @RequestParam(required = false) String typeAction,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
                        @RequestParam(defaultValue = "0") int page,
                        Model model) {
        model.addAttribute("pageTitle", "Journal d'audit");
        model.addAttribute("recherche", recherche);
        model.addAttribute("typeAction", typeAction);
        model.addAttribute("dateDebut", dateDebut);
        model.addAttribute("dateFin", dateFin);
        Page<AuditEvent> auditPage = auditService.rechercher(recherche, typeAction, dateDebut, dateFin, page, 30);
        model.addAttribute("auditEvents", auditPage);
        model.addAttribute("currentPage", auditPage.getNumber());
        model.addAttribute("totalPages", auditPage.getTotalPages());
        model.addAttribute("totalAuditEvents", auditService.compter());
        model.addAttribute("auditActorsCount", auditService.compterActeurs());
        model.addAttribute("lastAuditEvent", auditService.derniereActivite());
        return "admin/audit/index";
    }
}
