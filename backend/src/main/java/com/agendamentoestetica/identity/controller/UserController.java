package com.agendamentoestetica.identity.controller;

import com.agendamentoestetica.identity.dto.UserDtos;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.service.UserService;
import com.agendamentoestetica.identity.specification.UserFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade de cada usuário, então são conferidas em {@link UserService}. */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Usuários")
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    @Operation(operationId = "listUsers", summary = "Listar usuários por nome")
    public PageResponse<UserDtos.UserResponse> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) RoleCode role,
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return users.list(new UserFilter(search, role, unitId, active), page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getUser", summary = "Ver um usuário")
    public UserDtos.UserResponse get(@PathVariable UUID id) {
        return users.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createUser", summary = "Criar um usuário, ainda sem senha")
    public UserDtos.UserResponse create(@Valid @RequestBody UserDtos.CreateUserRequest request) {
        return users.create(request);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateUser", summary = "Editar, desativar ou reativar um usuário")
    public UserDtos.UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserDtos.UpdateUserRequest request) {
        return users.update(id, request);
    }

    @PutMapping("/{id}/roles")
    @Operation(operationId = "updateUserRoles", summary = "Definir os perfis de um usuário por unidade")
    public UserDtos.UserResponse updateRoles(
            @PathVariable UUID id, @Valid @RequestBody UserDtos.UpdateRolesRequest request) {
        return users.updateRoles(id, request);
    }

    @PostMapping("/{id}/access-link")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "issueAccessLink",
            summary = "Gerar um link de uso único para a pessoa definir a senha",
            description = "Invalida os links anteriores")
    public UserDtos.AccessLinkResponse issueAccessLink(@PathVariable UUID id) {
        return users.issueAccessLink(id);
    }
}
