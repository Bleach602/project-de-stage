package IFFPO_Web_Platform.notification.service;

import IFFPO_Web_Platform.notification.dto.NotificationDTO; import IFFPO_Web_Platform.notification.domain.TypeNotification;
import java.util.List;
public interface NotificationService {

 List<NotificationDTO> getNotifications(String email);

 org.springframework.data.domain.Page<NotificationDTO>
 getNotifications(String email, int page, int size);

 long countNouvelles(String email);

 void supprimerToutes(String email);

 void marquerLue(Long id, String email);

 void marquerToutesLues(String email);

 void supprimer(Long id, String email);

 void creerPourUtilisateur(String email, String titre, String message,
                           TypeNotification type, String icon, String lien);

 void notifierPermission(String permission, String titre, String message,
                         TypeNotification type, String icon, String lien);
}
