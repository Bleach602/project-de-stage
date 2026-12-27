package IFFPO_Web_Platform.sauvegarde.repository;

import IFFPO_Web_Platform.sauvegarde.domain.BackupRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BackupRecordRepository extends JpaRepository<BackupRecord, Long> {
    List<BackupRecord> findAllByStatusOrderByCreatedAtDesc(String status);
    Optional<BackupRecord> findByIdAndStatus(Long id, String status);
}
