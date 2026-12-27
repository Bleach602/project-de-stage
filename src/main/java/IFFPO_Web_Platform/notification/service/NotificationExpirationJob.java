package IFFPO_Web_Platform.notification.service;

import IFFPO_Web_Platform.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component; import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
@Component @RequiredArgsConstructor @Slf4j
public class NotificationExpirationJob {


 private final NotificationRepository repository;

 @Scheduled(cron="0 0 * * * *", zone="Africa/Douala") @Transactional

 public void supprimerNotificationsExpirees() {
  int n=repository.supprimerExpirees(LocalDateTime.now());

  if(n>0)log.info("{} notification(s) expirée(s) supprimée(s).",n); }
}
