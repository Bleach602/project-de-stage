package IFFPO_Web_Platform.candidature.controller.admin;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import IFFPO_Web_Platform.candidature.dto.SessionCandidatureDTO;
import IFFPO_Web_Platform.candidature.repository.CandidatureRepository;
import IFFPO_Web_Platform.candidature.service.SessionCandidatureService;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final CandidatureRepository candidatureRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final SessionCandidatureService sessionCandidatureService;

    @GetMapping
    public String dashboard(
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        model.addAttribute("totalCandidatures", candidatureRepository.count());
        model.addAttribute(
                "candidaturesEnAttente",
                candidatureRepository.countByStatutCandidature(StatutCandidature.EN_ATTENTE)
        );
        model.addAttribute("totalUtilisateurs", utilisateurRepository.count());

        SessionCandidatureDTO activeSession =
                sessionCandidatureService.getSessionActive();
        model.addAttribute("activeSession", activeSession);

        Page<Candidature> candidaturesPage = candidatureRepository.findAll(
                PageRequest.of(page, 5, Sort.by(Sort.Direction.DESC, "id"))
        );

        model.addAttribute("candidatures", candidaturesPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", candidaturesPage.getTotalPages());

        return "admin/dashboard";
    }
}
