package IFFPO_Web_Platform.sauvegarde.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "backup_record", indexes = @Index(name = "idx_backup_created_at", columnList = "created_at"))
public class BackupRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;
    @Column(name = "storage_key", nullable = false, length = 600)
    private String storageKey;
    @Column(nullable = false)
    private long sizeBytes;
    @Column(nullable = false)
    private boolean automatic;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(length = 1000)
    private String errorMessage;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public boolean isAutomatic() { return automatic; }
    public void setAutomatic(boolean automatic) { this.automatic = automatic; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    @Transient
    public String getFormattedSize() {
        if (sizeBytes < 1024) return sizeBytes + " o";
        if (sizeBytes < 1024 * 1024) return String.format("%.1f Ko", sizeBytes / 1024d);
        if (sizeBytes < 1024L * 1024 * 1024) return String.format("%.1f Mo", sizeBytes / (1024d * 1024));
        return String.format("%.2f Go", sizeBytes / (1024d * 1024 * 1024));
    }
}
