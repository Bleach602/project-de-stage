package IFFPO_Web_Platform.sauvegarde.repository;

import IFFPO_Web_Platform.sauvegarde.domain.BackupSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupScheduleRepository extends JpaRepository<BackupSchedule, Long> {
}
