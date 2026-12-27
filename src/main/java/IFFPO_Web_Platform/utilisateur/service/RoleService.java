package IFFPO_Web_Platform.utilisateur.service;

import IFFPO_Web_Platform.utilisateur.dto.RoleDTO;
import IFFPO_Web_Platform.utilisateur.domain.Role;

import java.util.List;

public interface RoleService {

    List<Role> listerTous();
    Role trouverParId(Long id);
    Role creer(RoleDTO dto);
    Role modifier(Long id, RoleDTO dto);
    void supprimer(Long id);
}
