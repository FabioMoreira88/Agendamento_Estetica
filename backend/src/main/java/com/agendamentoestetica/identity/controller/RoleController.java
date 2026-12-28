package com.agendamentoestetica.identity.controller;

import com.agendamentoestetica.identity.dto.RoleDtos;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.service.RoleService;
import com.agendamentoestetica.shared.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Perfis e permissões")
public class RoleController {

    private final RoleService roles;

    public RoleController(RoleService roles) {
        this.roles = roles;
    }

    @GetMapping("/roles")
    @Operation(operationId = "listRoles", summary = "Listar os perfis e suas permissões")
    public List<RoleDtos.RoleResponse> list() {
        CurrentUser.requireScope("user:read");
        return roles.list();
    }

    @PutMapping("/roles/{code}/permissions")
    @PreAuthorize("hasAuthority('role:manage')")
    @Operation(operationId = "updateRolePermissions", summary = "Alterar as permissões de um perfil")
    public RoleDtos.RoleResponse update(
            @PathVariable RoleCode code, @Valid @RequestBody RoleDtos.UpdatePermissionsRequest request) {
        return roles.updatePermissions(code, request);
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('role:manage')")
    @Operation(operationId = "listPermissions", summary = "Listar todas as permissões")
    public List<RoleDtos.PermissionResponse> listPermissions() {
        return roles.listPermissions();
    }
}
