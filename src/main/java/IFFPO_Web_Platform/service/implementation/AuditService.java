package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.config.CustomUserDetails;
import IFFPO_Web_Platform.entity.AuditEvent;
import IFFPO_Web_Platform.repository.AuditEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AuditService {
    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void enregistrer(Authentication authentication, String actionType,
                            String actionLabel, String targetLabel, Object targetId) {
        if (authentication == null || !authentication.isAuthenticated()) return;

        String actorName = authentication.getName();
        String actorEmail = authentication.getName();
        if (authentication.getPrincipal() instanceof CustomUserDetails principal) {
            var user = principal.getUtilisateur();
            actorName = (user.getPrenom() + " " + user.getNom()).trim();
            actorEmail = user.getEmail();
        }

        AuditEvent event = new AuditEvent();
        event.setActorName(actorName);
        event.setActorEmail(actorEmail);
        event.setActionType(actionType);
        event.setActionLabel(actionLabel);
        event.setTargetLabel(targetLabel);
        event.setTargetId(targetId == null ? null : String.valueOf(targetId));
        event.setCreatedAt(LocalDateTime.now());
        repository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<AuditEvent> rechercher(String recherche, String typeAction,
                                       LocalDate dateDebut, LocalDate dateFin, int page, int size) {
        LocalDateTime debut = dateDebut == null ? null : dateDebut.atStartOfDay();
        LocalDateTime fin = dateFin == null ? null : dateFin.atTime(LocalTime.MAX);
        String terme = recherche == null ? "" : recherche.trim();
        String action = typeAction == null ? "" : typeAction.trim();
        LocalDateTime borneDebut = debut == null ? LocalDateTime.of(1, 1, 1, 0, 0) : debut;
        LocalDateTime borneFin = fin == null
                ? LocalDateTime.of(9999, 12, 31, 23, 59, 59, 999_999_000)
                : fin;
        int pageIndex = Math.max(0, page);
        int pageSize = Math.max(1, Math.min(size, 50));
        return repository.search(terme, action, borneDebut, borneFin,
                LocalDateTime.now().minusDays(7),
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Transactional(readOnly = true)
    public long compter() { return repository.count(); }

    @Transactional(readOnly = true)
    public long compterActeurs() { return repository.countDistinctActors(); }

    @Transactional(readOnly = true)
    public LocalDateTime derniereActivite() { return repository.findLatestEventAt(); }

    @Scheduled(cron = "0 0 * * * *", zone = "Africa/Douala")
    @Transactional
    public void purgerEvenementsExpires() {
        repository.deleteOlderThan(LocalDateTime.now().minusDays(7));
    }
}