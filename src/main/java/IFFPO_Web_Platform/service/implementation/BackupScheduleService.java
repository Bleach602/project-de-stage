package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.entity.BackupSchedule;
import IFFPO_Web_Platform.repository.BackupScheduleRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

@Service
public class BackupScheduleService {
    private static final long SCHEDULE_ID = 1L;
    private final BackupScheduleRepository repository;
    private final PostgresBackupService backupService;

    public BackupScheduleService(BackupScheduleRepository repository, PostgresBackupService backupService) {
        this.repository = repository;
        this.backupService = backupService;
    }

    @Transactional(readOnly = true)
    public BackupSchedule getSchedule() {
        return repository.findById(SCHEDULE_ID).orElseGet(BackupSchedule::new);
    }

    @Transactional
    public BackupSchedule save(boolean enabled, String frequency, LocalTime executionTime, Integer dayOfWeek) {
        if (!"DAILY".equals(frequency) && !"WEEKLY".equals(frequency))
            throw new IllegalArgumentException("Fréquence de sauvegarde invalide.");
        if (executionTime == null)
            throw new IllegalArgumentException("Veuillez choisir une heure d'exécution.");
        if ("WEEKLY".equals(frequency) && (dayOfWeek == null || dayOfWeek < 1 || dayOfWeek > 7))
            throw new IllegalArgumentException("Jour de la semaine invalide.");

        BackupSchedule schedule = repository.findById(SCHEDULE_ID).orElseGet(BackupSchedule::new);
        schedule.setEnabled(enabled);
        schedule.setFrequency(frequency);
        schedule.setExecutionTime(executionTime);
        schedule.setDayOfWeek(dayOfWeek == null ? 1 : dayOfWeek);
        return repository.save(schedule);
    }

    @Scheduled(cron = "0 * * * * *", zone = "Africa/Douala")
    public synchronized void executeIfDue() {
        BackupSchedule schedule = repository.findById(SCHEDULE_ID).orElse(null);
        if (schedule == null || !schedule.isEnabled()) return;

        LocalDateTime now = LocalDateTime.now(ZoneId.of("Africa/Douala"));
        LocalDate today = now.toLocalDate();
        if (now.getHour() != schedule.getExecutionTime().getHour()
                || now.getMinute() != schedule.getExecutionTime().getMinute()
                || today.equals(schedule.getLastRunDate())) return;

        if ("WEEKLY".equals(schedule.getFrequency())
                && today.getDayOfWeek().getValue() != schedule.getDayOfWeek()) return;

        backupService.createBackup(true);
        schedule.setLastRunDate(today);
        repository.save(schedule);
    }
}