package IFFPO_Web_Platform.sauvegarde.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "backup_schedule")
public class BackupSchedule {
    @Id
    private Long id = 1L;
    @Column(nullable = false)
    private boolean enabled;
    @Column(nullable = false, length = 12)
    private String frequency = "DAILY";
    @Column(name = "execution_time", nullable = false)
    private LocalTime executionTime = LocalTime.of(2, 0);
    @Column(name = "day_of_week")
    private Integer dayOfWeek = 1;
    @Column(name = "last_run_date")
    private LocalDate lastRunDate;

    public Long getId() { return id; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public LocalTime getExecutionTime() { return executionTime; }
    public void setExecutionTime(LocalTime executionTime) { this.executionTime = executionTime; }
    public Integer getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(Integer dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public LocalDate getLastRunDate() { return lastRunDate; }
    public void setLastRunDate(LocalDate lastRunDate) { this.lastRunDate = lastRunDate; }
}
