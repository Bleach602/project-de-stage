package IFFPO_Web_Platform.candidature.controller.admin;

import IFFPO_Web_Platform.candidature.dto.SessionCandidatureDTO;
import IFFPO_Web_Platform.candidature.service.SessionCandidatureService;
import IFFPO_Web_Platform.formation.service.FiliereService;
import IFFPO_Web_Platform.audit.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/dashboard/sessions")
@PreAuthorize("hasAuthority('PERM_GESTION_SESSIONS')")
public class SessionController {

    private final SessionCandidatureService sessionCandidatureService;
    private final FiliereService filiereService;
    private final AuditService auditService;

    public SessionController(
            SessionCandidatureService sessionCandidatureService,
            FiliereService filiereService,
            AuditService auditService
    ) {
        this.sessionCandidatureService = sessionCandidatureService;
        this.filiereService = filiereService;
        this.auditService = auditService;
    }

    @GetMapping
    public String listeSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "3") int size,
            Model model
    ) {
        Page<SessionCandidatureDTO> sessionPage =
                sessionCandidatureService.findSessionPagined(page, size);

        model.addAttribute("sessionPage", sessionPage);
        model.addAttribute("sessions", sessionPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", sessionPage.getTotalPages());

        if (!model.containsAttribute("createSessionDTO")) {
            model.addAttribute("createSessionDTO", new SessionCandidatureDTO());
        }
        if (!model.containsAttribute("editSessionDTO")) {
            model.addAttribute("editSessionDTO", new SessionCandidatureDTO());
        }

        model.addAttribute("toutesLesFilieres", filiereService.toutesFilieres());
        return "admin/session/list";
    }

    @PostMapping("/creer")
    public String saveSession(
            @Valid @ModelAttribute("createSessionDTO") SessionCandidatureDTO dto,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "org.springframework.validation.BindingResult.createSessionDTO",
                    bindingResult
            );
            redirectAttributes.addFlashAttribute("createSessionDTO", dto);
            redirectAttributes.addFlashAttribute("showCreateModal", true);
            return "redirect:/dashboard/sessions";
        }

        try {
            sessionCandidatureService.createSessionCandidature(dto);
            auditService.enregistrer(
                    authentication,
                    "SESSION",
                    "Création d'une session",
                    dto.getAnneeAcademique(),
                    null
            );
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Une nouvelle session a été ajoutée."
            );
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            redirectAttributes.addFlashAttribute("createSessionDTO", dto);
            redirectAttributes.addFlashAttribute("showCreateModal", true);
        }

        return "redirect:/dashboard/sessions";
    }

    @GetMapping("/modifier/{id}")
    public String showUpdateForm(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "3") int size,
            Model model
    ) {
        Page<SessionCandidatureDTO> sessionPage =
                sessionCandidatureService.findSessionPagined(page, size);

        model.addAttribute("sessionPage", sessionPage);
        model.addAttribute("sessions", sessionPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", sessionPage.getTotalPages());
        model.addAttribute("editSessionDTO", sessionCandidatureService.trouverParId(id));
        model.addAttribute("createSessionDTO", new SessionCandidatureDTO());
        model.addAttribute("showEditModal", true);
        model.addAttribute("toutesLesFilieres", filiereService.toutesFilieres());

        return "admin/session/list";
    }

    @PostMapping("/modifier/{id}")
    public String updateSession(
            @PathVariable Long id,
            @Valid @ModelAttribute("editSessionDTO") SessionCandidatureDTO dto,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "3") int size,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            Page<SessionCandidatureDTO> sessionPage =
                    sessionCandidatureService.findSessionPagined(page, size);

            model.addAttribute("sessionPage", sessionPage);
            model.addAttribute("sessions", sessionPage.getContent());
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", sessionPage.getTotalPages());
            model.addAttribute("createSessionDTO", new SessionCandidatureDTO());
            model.addAttribute("toutesLesFilieres", filiereService.toutesFilieres());
            model.addAttribute("showEditModal", true);
            return "admin/session/list";
        }

        try {
            sessionCandidatureService.updateSessionCandidature(id, dto);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Session modifiée avec succès !"
            );
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }

        return "redirect:/dashboard/sessions";
    }

    @GetMapping("/open/{id}")
    public String openSession(
            @PathVariable Long id,
            Authentication authentication
    ) {
        sessionCandidatureService.openSessionCandidature(id);
        auditService.enregistrer(
                authentication,
                "SESSION",
                "Ouverture d'une session",
                "Session #" + id,
                id
        );
        return "redirect:/dashboard/sessions";
    }

    @GetMapping("/close/{id}")
    public String closeSession(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            sessionCandidatureService.closeSessionCandidature(id);
            auditService.enregistrer(
                    authentication,
                    "SESSION",
                    "Fermeture d'une session",
                    "Session #" + id,
                    id
            );
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "La session a été fermée avec succès."
            );
        } catch (Exception exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }

        return "redirect:/dashboard/sessions";
    }
}
