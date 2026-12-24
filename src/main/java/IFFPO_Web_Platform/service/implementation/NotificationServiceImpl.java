package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.dto.NotificationDTO;
import IFFPO_Web_Platform.entity.Notification;
import IFFPO_Web_Platform.entity.Utilisateur;
import IFFPO_Web_Platform.entity.enums.TypeNotification;
import IFFPO_Web_Platform.repository.NotificationRepository;
import IFFPO_Web_Platform.repository.UtilisateurRepository;
import IFFPO_Web_Platform.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRepository;
    private final UtilisateurRepository utilisateurRepository;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDTO> getNotifications(String email) { return getNotifications(email, 0, 50).getContent(); }
    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<NotificationDTO> getNotifications(String email, int page, int size) {
        return notificationRepository.visibles(email, LocalDateTime.now(), PageRequest.of(Math.max(0,page), Math.max(1,Math.min(size,50)))).map(this::toDto);
    }
    @Override
    @Transactional(readOnly = true)
    public long countNouvelles(String email) { return notificationRepository.compterVisibles(email, LocalDateTime.now()); }
    @Override
    public void supprimerToutes(String email) { notificationRepository.supprimerToutes(email, LocalDateTime.now()); }

    @Override
    public void marquerLue(Long id, String email) {
        Notification notification = ownedNotification(id, email);
        if (!notification.isLue()) {
            notification.setLue(true);
            notification.setDateLecture(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Override
    public void marquerToutesLues(String email) {
        notificationRepository.marquerToutesLues(email, LocalDateTime.now());
    }

    @Override
    public void supprimer(Long id, String email) {
        notificationRepository.delete(ownedNotification(id, email));
    }

    @Override
    public void creerPourUtilisateur(String email, String titre, String message,
                                     TypeNotification type, String icon, String lien) {
        Utilisateur destinataire = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Destinataire introuvable."));
        notificationRepository.save(build(destinataire, titre, message, type, icon, lien));
    }

    @Override
    public void notifierPermission(String permission, String titre, String message,
                                   TypeNotification type, String icon, String lien) {
        List<Utilisateur> destinataires = utilisateurRepository.findUtilisateursAvecPermission(
                permission, PageRequest.of(0, 1000));
        if (destinataires.isEmpty()) return;
        List<Notification> notifications = destinataires.stream()
                .map(user -> { Notification n = build(user, titre, message, type, icon, lien); n.setPermissionRequise(permission); return n; })
                .toList();
        notificationRepository.saveAll(notifications);
    }

    private Notification ownedNotification(Long id, String email) {
        return notificationRepository.visible(id, email, LocalDateTime.now())
                .orElseThrow(() -> new IllegalArgumentException("Notification introuvable."));
    }

    private Notification build(Utilisateur user, String titre, String message,
                               TypeNotification type, String icon, String lien) {
        if (titre == null || titre.isBlank() || message == null || message.isBlank() || type == null) {
            throw new IllegalArgumentException("Le titre, le message et le type sont obligatoires.");
        }
        Notification notification = new Notification();
        notification.setUtilisateur(user);
        notification.setTitre(titre);
        notification.setMessage(message);
        notification.setType(type);
        notification.setIcon(icon);
        notification.setLien(lien);
        return notification;
    }

    private NotificationDTO toDto(Notification notification) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId(notification.getId());
        dto.setTitre(notification.getTitre());
        dto.setMessage(notification.getMessage());
        dto.setDate(notification.getDateCreation());
        dto.setType(notification.getType());
        dto.setIcon(notification.getIcon());
        dto.setLien(notification.getLien());
        dto.setNouvelle(!notification.isLue());
        return dto;
    }
}
