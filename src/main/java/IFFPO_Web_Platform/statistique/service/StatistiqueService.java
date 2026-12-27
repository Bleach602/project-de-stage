package IFFPO_Web_Platform.statistique.service;

import IFFPO_Web_Platform.statistique.dto.StatistiqueDTO;
import IFFPO_Web_Platform.statistique.dto.StatistiqueGraphiquesDTO;

public interface StatistiqueService {

    StatistiqueDTO calculerStatistiques();
    StatistiqueGraphiquesDTO calculerGraphiques(String periode);

}
