package IFFPO_Web_Platform.dto;

import IFFPO_Web_Platform.entity.enums.TypeNotification;
import java.time.LocalDateTime;

public class NotificationDTO {
    private Long id;
    private String titre;
    private String message;
    private LocalDateTime date;
    private TypeNotification type;
    private boolean nouvelle;
    private String icon;
    private String lien;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public TypeNotification getType() { return type; }
    public void setType(TypeNotification type) { this.type = type; }
    public boolean isNouvelle() { return nouvelle; }
    public void setNouvelle(boolean nouvelle) { this.nouvelle = nouvelle; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getLien() { return lien; }
    public void setLien(String lien) { this.lien = lien; }
}
