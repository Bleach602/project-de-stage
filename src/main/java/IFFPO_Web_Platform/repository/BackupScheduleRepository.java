package IFFPO_Web_Platform.repository;

import IFFPO_Web_Platform.entity.BackupSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupScheduleRepository extends JpaRepository<BackupSchedule, Long> {
}