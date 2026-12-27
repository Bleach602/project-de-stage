package IFFPO_Web_Platform.utilisateur.service;

import IFFPO_Web_Platform.utilisateur.dto.RoleDTO;
import IFFPO_Web_Platform.utilisateur.domain.Permissions;
import IFFPO_Web_Platform.utilisateur.domain.Role;
import IFFPO_Web_Platform.utilisateur.repository.PermissionRepository;
import IFFPO_Web_Platform.utilisateur.repository.RoleRepository;
import IFFPO_Web_Platform.utilisateur.service.RoleService;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public RoleServiceImpl(RoleRepository roleRepository, PermissionRepository permissionRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Override
    public List<Role> listerTous() {
        return roleRepository.findAll();
    }

    @Override
    public Role trouverParId(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(()->new RuntimeException("Role non trouvé."));
    }

    @Override
    public Role creer(RoleDTO dto) {

        if ("ROLE_GESTIONNAIRE_SYSTEME".equalsIgnoreCase(dto.getIntitule())) throw new IllegalArgumentException("Ce rôle est réservé au système.");
        Role role = new Role();
        role.setIntitule(dto.getIntitule());
        role.setPermissions(resoudrePermissions(dto.getPermissionIds()));

        return roleRepository.save(role);
    }

    @Override
    public Role modifier(Long id, RoleDTO dto) {

        Role role = trouverParId(id);
        if ("ROLE_GESTIONNAIRE_SYSTEME".equals(role.getIntitule())
                || "ROLE_GESTIONNAIRE_SYSTEME".equalsIgnoreCase(dto.getIntitule())) {
            throw new IllegalArgumentException("Le rôle gestionnaire système est réservé au système.");
        }
        role.setIntitule(dto.getIntitule());
        role.setPermissions(resoudrePermissions(dto.getPermissionIds()));

        return roleRepository.save(role);
    }

    @Override
    public void supprimer(Long id) {
        Role role = trouverParId(id);
        if ("ROLE_GESTIONNAIRE_SYSTEME".equals(role.getIntitule())) throw new IllegalArgumentException("Le rôle gestionnaire système ne peut pas être supprimé.");
        roleRepository.delete(role);
    }

    private Set<Permissions> resoudrePermissions(List<Long> ids){

        if (ids == null || ids.isEmpty()){
            return new HashSet<>();
        }

        Set<Permissions> permissions = new HashSet<>(permissionRepository.findAllById(ids));
        permissions.removeIf(permission -> "PERM_GERER_CONFIGURATION".equals(permission.getNom()));
        return permissions;
    }



}
