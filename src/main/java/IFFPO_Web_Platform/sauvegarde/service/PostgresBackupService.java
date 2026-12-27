package IFFPO_Web_Platform.sauvegarde.service;

import IFFPO_Web_Platform.sauvegarde.domain.BackupRecord;
import IFFPO_Web_Platform.sauvegarde.repository.BackupRecordRepository;
import IFFPO_Web_Platform.stockage.provider.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class PostgresBackupService {
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final StorageService storage;
    private final BackupRecordRepository repository;

    @Value("${spring.datasource.url}") private String jdbcUrl;
    @Value("${spring.datasource.username}") private String username;
    @Value("${spring.datasource.password}") private String password;
    @Value("${storage.provider:B2}") private String storageProvider;

    public PostgresBackupService(StorageService storage, BackupRecordRepository repository) {
        this.storage = storage;
        this.repository = repository;
    }

    public BackupRecord createBackup(boolean automatic) {
        Path dump = null;
        Path errorLog = null;
        try {
            if (!"B2".equalsIgnoreCase(storageProvider))
                throw new IllegalStateException("Les sauvegardes système doivent être envoyées vers B2. Configurez STORAGE_PROVIDER=B2.");
            DatabaseLocation db = parseJdbcUrl(jdbcUrl);
            dump = Files.createTempFile("iffpo-postgres-", ".dump");
            errorLog = Files.createTempFile("iffpo-pg-dump-", ".log");

            ProcessBuilder builder = new ProcessBuilder(
                    "pg_dump", "--format=custom", "--no-owner", "--no-privileges",
                    "--host=" + db.host(), "--port=" + db.port(),
                    "--username=" + username, "--file=" + dump.toString(),
                    db.database()
            );
            builder.environment().put("PGPASSWORD", password);
            builder.redirectError(errorLog.toFile());
            Process process = builder.start();
            boolean finished = process.waitFor(5, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("Le délai maximal de sauvegarde (5 minutes) est dépassé.");
            }
            if (process.exitValue() != 0 || Files.size(dump) == 0) {
                String detail = Files.readString(errorLog);
                throw new IllegalStateException("pg_dump a échoué : " + detail.substring(0, Math.min(detail.length(), 700)));
            }

            long sizeBytes = Files.size(dump);
            LocalDateTime now = LocalDateTime.now();
            String fileName = "iffpo-postgresql-" + now.format(FILE_DATE) + ".dump";
            String key = "backups/postgresql/" + fileName;
            storage.store(dump, key, "application/octet-stream");

            BackupRecord record = new BackupRecord();
            record.setFileName(fileName);
            record.setStorageKey(key);
            record.setSizeBytes(sizeBytes);
            record.setAutomatic(automatic);
            record.setStatus("SUCCESS");
            record.setCreatedAt(now);
            return repository.save(record);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de créer ou transférer la sauvegarde PostgreSQL. Vérifiez pg_dump et le stockage B2.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("La sauvegarde PostgreSQL a été interrompue.", e);
        } finally {
            deleteQuietly(dump);
            deleteQuietly(errorLog);
        }
    }

    @Transactional(readOnly = true)
    public List<BackupRecord> history() {
        return repository.findAllByStatusOrderByCreatedAtDesc("SUCCESS");
    }

    @Transactional(readOnly = true)
    public BackupRecord findSuccessful(Long id) {
        return repository.findByIdAndStatus(id, "SUCCESS")
                .orElseThrow(() -> new IllegalArgumentException("Sauvegarde introuvable."));
    }

    public byte[] download(BackupRecord record) {
        return storage.read(record.getStorageKey());
    }

    private static DatabaseLocation parseJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:postgresql://"))
            throw new IllegalStateException("L'URL JDBC PostgreSQL est invalide.");
        URI uri = URI.create(jdbcUrl.substring("jdbc:".length()));
        String database = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
        if (uri.getHost() == null || database.isBlank())
            throw new IllegalStateException("Impossible de déterminer l'hôte ou la base PostgreSQL.");
        return new DatabaseLocation(uri.getHost(), uri.getPort() < 0 ? "5432" : String.valueOf(uri.getPort()), database);
    }

    private static void deleteQuietly(Path path) {
        if (path == null) return;
        try { Files.deleteIfExists(path); } catch (IOException ignored) { }
    }

    private record DatabaseLocation(String host, String port, String database) { }
}
