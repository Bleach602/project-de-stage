package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.implementation.AuditService;
import IFFPO_Web_Platform.service.implementation.PostgresBackupService;
import IFFPO_Web_Platform.entity.BackupRecord;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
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
    private final PostgresBackupService backupService;

    public AdminOperationsController(AuditService auditService, PostgresBackupService backupService) {
        this.auditService = auditService;
        this.backupService = backupService;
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
        var history = backupService.history();
        model.addAttribute("backupHistory", history);
        model.addAttribute("lastBackupAt", history.isEmpty() ? null : history.get(0).getCreatedAt());
        model.addAttribute("lastBackupName", history.isEmpty() ? null : history.get(0).getFileName());
        return "admin/configuration/index";
    }

    @PostMapping("/parametres/sauvegardes")
    @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
    public String lancerSauvegarde(RedirectAttributes flash) {
        try {
            BackupRecord backup = backupService.createBackup(false);
            flash.addFlashAttribute("successMessage",
                    "Sauvegarde créée et transférée vers B2 : " + backup.getFileName());
        } catch (Exception e) {
            flash.addFlashAttribute("errorMessage",
                    "La sauvegarde a échoué : " + e.getMessage());
        }
        return "redirect:/dashboard/parametres";
    }

    @GetMapping("/parametres/sauvegardes/{id}")
    @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
    public void telechargerSauvegarde(@PathVariable Long id, HttpServletResponse response) throws IOException {
        BackupRecord backup = backupService.findSuccessful(id);
        byte[] content = backupService.download(backup);
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + backup.getFileName().replace("\"", "") + "\"");
        response.setContentLength(content.length);
        response.getOutputStream().write(content);
        response.flushBuffer();
    }
}