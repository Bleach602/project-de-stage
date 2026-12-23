package IFFPO_Web_Platform.repository;

import IFFPO_Web_Platform.entity.BackupRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BackupRecordRepository extends JpaRepository<BackupRecord, Long> {
    List<BackupRecord> findAllByStatusOrderByCreatedAtDesc(String status);
    Optional<BackupRecord> findByIdAndStatus(Long id, String status);
}