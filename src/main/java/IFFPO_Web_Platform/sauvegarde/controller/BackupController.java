package IFFPO_Web_Platform.sauvegarde.controller;

import IFFPO_Web_Platform.audit.service.AuditService;
import IFFPO_Web_Platform.sauvegarde.domain.BackupRecord;
import IFFPO_Web_Platform.sauvegarde.service.BackupScheduleService;
import IFFPO_Web_Platform.sauvegarde.service.PostgresBackupService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalTime;

@Controller
@RequestMapping("/dashboard")
public class BackupController {
    private final AuditService auditService;
    private final PostgresBackupService backupService;
    private final BackupScheduleService scheduleService;

    public BackupController(AuditService auditService, PostgresBackupService backupService, BackupScheduleService scheduleService) {
        this.auditService = auditService;
        this.backupService = backupService;
        this.scheduleService = scheduleService;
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
            flash.addFlashAttribute("successMessage", "Sauvegarde créée et transférée vers B2 : " + backup.getFileName());
        } catch (Exception e) {
            flash.addFlashAttribute("errorMessage", "La sauvegarde a échoué : " + e.getMessage());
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
