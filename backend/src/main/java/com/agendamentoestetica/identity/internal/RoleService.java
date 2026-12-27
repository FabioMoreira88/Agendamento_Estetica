package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RoleService {

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AuditTrail audit;

    RoleService(RoleRepository roles, PermissionRepository permissions, AuditTrail audit) {
        this.roles = roles;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    List<RoleDtos.RoleResponse> list() {
        return roles.findAll().stream()
                .sorted((a, b) -> a.getCode().compareTo(b.getCode()))
                .map(RoleService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    List<RoleDtos.PermissionResponse> listPermissions() {
        return permissions.findAll(Sort.by("code")).stream()
                .map(permission -> new RoleDtos.PermissionResponse(
                        permission.getCode(), permission.getDescription(), permission.isAdminOnly()))
                .toList();
    }

    @Transactional
    RoleDtos.RoleResponse updatePermissions(RoleCode code, RoleDtos.UpdatePermissionsRequest request) {
        Role role = roles.findById(code).orElseThrow();
        if (!role.isEditable()) {
            throw ApiException.conflict("As permissões do perfil " + role.getName() + " são fixas.");
        }
        role.requireVersion(request.version());
        Set<String> allowed = permissions.findAll().stream()
                .filter(permission -> !permission.isAdminOnly())
                .map(Permission::getCode)
                .collect(Collectors.toSet());
        if (!allowed.containsAll(request.permissions())) {
            throw new ApiException(
                    ErrorCode.INVALID_REQUEST, "Há uma permissão desconhecida ou exclusiva do Administrador.");
        }

        List<String> before = List.copyOf(role.getPermissions());
        role.replacePermissions(request.permissions());
        roles.flush();
        List<String> after = List.copyOf(role.getPermissions());
        if (!before.equals(after)) {
            audit.record(new AuditEntry(
                    "role.permissions_changed",
                    "role",
                    null,
                    null,
                    Map.of(code.name(), new AuditEntry.Change(before, after))));
        }
        return toResponse(role);
    }

    private static RoleDtos.RoleResponse toResponse(Role role) {
        RoleCode code = role.getCode();
        return new RoleDtos.RoleResponse(
                code,
                role.getName(),
                role.isEditable(),
                code.isCompanyWide(),
                CurrentUser.isAdmin() || !code.isPrivileged(),
                role.getVersion(),
                List.copyOf(role.getPermissions()));
    }
}
