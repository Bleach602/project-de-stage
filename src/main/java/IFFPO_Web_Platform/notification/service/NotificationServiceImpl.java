package IFFPO_Web_Platform.notification.service;

import IFFPO_Web_Platform.notification.dto.NotificationDTO;
import IFFPO_Web_Platform.notification.domain.Notification;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.notification.domain.TypeNotification;
import IFFPO_Web_Platform.notification.repository.NotificationRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime; import java.util.List;

@Service @RequiredArgsConstructor @Transactional
public class NotificationServiceImpl implements NotificationService {


 private final NotificationRepository notificationRepository;
 private final UtilisateurRepository utilisateurRepository;

 @Override @Transactional(readOnly = true)
 public List<NotificationDTO> getNotifications(String email)
 { return getNotifications(email, 0, 50).getContent(); }

 @Override @Transactional(readOnly = true) public org.springframework.data.domain.Page<NotificationDTO>

 getNotifications(String email, int page, int size) {
  return notificationRepository.visibles(email, LocalDateTime.now(), PageRequest.of(Math.max(0,page),
          Math.max(1,Math.min(size,50)))).map(this::toDto);
 }

 @Override @Transactional(readOnly = true)
 public long countNouvelles(String email)
 { return notificationRepository.compterVisibles(email, LocalDateTime.now()); }


 @Override public void supprimerToutes(String email) { notificationRepository.supprimerToutes(email, LocalDateTime.now()); }

 @Override public void marquerLue(Long id, String email)
 { Notification n=ownedNotification(id,email);
  if(!n.isLue()){n.setLue(true);n.setDateLecture(LocalDateTime.now());notificationRepository.save(n);} }

 @Override public void marquerToutesLues(String email)
 { notificationRepository.marquerToutesLues(email, LocalDateTime.now()); }

 @Override public void supprimer(Long id, String email)
 { notificationRepository.delete(ownedNotification(id,email)); }

 @Override public void creerPourUtilisateur(String email,String titre,String message,TypeNotification type,String icon,String lien) {
  Utilisateur user=utilisateurRepository.findByEmail(email).orElseThrow(()->new IllegalArgumentException("Destinataire introuvable."));
  notificationRepository.save(build(user,titre,message,type,icon,lien));
 }
 @Override public void notifierPermission(String permission,String titre,String message,TypeNotification type,String icon,String lien) {

  List<Utilisateur> users=utilisateurRepository.findUtilisateursAvecPermission(permission,PageRequest.of(0,1000)); if(users.isEmpty())return;

  List<Notification> notifications=users.stream().map(user->{Notification n=build(user,titre,message,type,icon,lien);n.setPermissionRequise(permission);return n;}).toList(); notificationRepository.saveAll(notifications);

 }

 private Notification ownedNotification(Long id,String email) { return notificationRepository.visible(id,email,LocalDateTime.now()).orElseThrow(()->new IllegalArgumentException("Notification introuvable.")); }

 private Notification build(Utilisateur user,String titre,String message,TypeNotification type,String icon,String lien) {

  if(titre==null||titre.isBlank()||message==null||message.isBlank()||type==null)throw new IllegalArgumentException("Le titre, le message et le type sont obligatoires.");

  Notification n=new Notification();n.setUtilisateur(user);n.setTitre(titre);n.setMessage(message);n.setType(type);n.setIcon(icon);n.setLien(lien);return n;
 }

 private NotificationDTO toDto(Notification n) { NotificationDTO d=new NotificationDTO();d.setId(n.getId());d.setTitre(n.getTitre());d.setMessage(n.getMessage());d.setDate(n.getDateCreation());d.setType(n.getType());d.setIcon(n.getIcon());d.setLien(n.getLien());d.setNouvelle(!n.isLue());return d; }
}

