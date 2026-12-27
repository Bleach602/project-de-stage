package IFFPO_Web_Platform.audit.domain;

import jakarta.persistence.*;
import lombok.Setter;
import lombok.Getter;


import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "audit_event", indexes = {
        @Index(name = "idx_audit_created_at", columnList = "created_at"),
        @Index(name = "idx_audit_action_type", columnList = "action_type"),
        @Index(name = "idx_audit_actor_email", columnList = "actor_email")
})
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_name", nullable = false, length = 90)
    private String actorName;

    @Column(name = "actor_email", nullable = false, length = 90)
    private String actorEmail;

    @Column(name = "action_type", nullable = false, length = 40)
    private String actionType;

    @Column(name = "action_label", nullable = false, length = 90)
    private String actionLabel;

    @Column(name = "target_label", length = 100)
    private String targetLabel;

    @Column(name = "target_id", length = 80)
    private String targetId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

}