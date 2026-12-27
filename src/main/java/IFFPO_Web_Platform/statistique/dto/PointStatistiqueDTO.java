package IFFPO_Web_Platform.statistique.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class PointStatistiqueDTO {

    private String label;
    private long valeur;

}
