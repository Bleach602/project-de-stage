package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.service.implementation.AuditService;
import IFFPO_Web_Platform.service.implementation.PostgresBackupService;
import IFFPO_Web_Platform.service.implementation.BackupScheduleService;
import java.time.LocalTime;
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
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.data.domain.Page;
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
    private final BackupScheduleService scheduleService;

    public AdminOperationsController(AuditService auditService, PostgresBackupService backupService, BackupScheduleService scheduleService) {
        this.auditService = auditService;
        this.backupService = backupService;
        this.scheduleService = scheduleService;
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
        Page<IFFPO_Web_Platform.entity.AuditEvent> auditPage = auditService.rechercher(recherche, typeAction, dateDebut, dateFin, page, 30);
        model.addAttribute("auditEvents", auditPage);
        model.addAttribute("currentPage", auditPage.getNumber());
        model.addAttribute("totalPages", auditPage.getTotalPages());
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
        model.addAttribute("backupSchedule", scheduleService.getSchedule());
        return "admin/configuration/index";
    }

    @PostMapping("/parametres/sauvegardes")
    @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
    public String lancerSauvegarde(Authentication authentication, RedirectAttributes flash) {
        try {
            BackupRecord backup = backupService.createBackup(false);
            auditService.enregistrer(authentication, "SAUVEGARDE", "Sauvegarde manuelle de la base PostgreSQL", backup.getFileName(), backup.getId());
            flash.addFlashAttribute("successMessage",
                    "Sauvegarde créée et transférée vers B2 : " + backup.getFileName());
        } catch (Exception e) {
            flash.addFlashAttribute("errorMessage",
                    "La sauvegarde a échoué : " + e.getMessage());
        }
        return "redirect:/dashboard/parametres";
    }

    @PostMapping("/parametres/planification")
    @PreAuthorize("hasAuthority('PERM_GERER_CONFIGURATION')")
    public String enregistrerPlanification(Authentication authentication,
                                           @RequestParam(defaultValue = "false") boolean enabled,
                                           @RequestParam String frequency,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime executionTime,
                                           @RequestParam(required = false) Integer dayOfWeek,
                                           RedirectAttributes flash) {
        try {
            scheduleService.save(enabled, frequency, executionTime, dayOfWeek);
            auditService.enregistrer(authentication, "SAUVEGARDE", "Modification de la planification des sauvegardes",
                    enabled ? "Planification " + frequency + " à " + executionTime : "Planification désactivée", 1L);
            flash.addFlashAttribute("successMessage", "La planification des sauvegardes a été enregistrée.");
        } catch (Exception e) {
            flash.addFlashAttribute("errorMessage", "Impossible d'enregistrer la planification : " + e.getMessage());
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