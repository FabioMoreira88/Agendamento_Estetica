package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.dto.UserDtos;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.RoleAssignmentRepository;
import com.agendamentoestetica.identity.repository.UserSessionRepository;
import com.agendamentoestetica.identity.repository.UserTokenRepository;
import com.agendamentoestetica.identity.specification.UserFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Sort BY_NAME = Sort.by("name", "id");

    private final AppUserRepository users;
    private final RoleAssignmentRepository assignments;
    private final UserSessionRepository sessions;
    private final UserTokenRepository links;
    private final PasswordService passwords;
    private final UserAccessPolicy policy;
    private final UnitDirectory units;
    private final AuditTrail audit;
    private final EntityManager entityManager;

    public UserService(
            AppUserRepository users,
            RoleAssignmentRepository assignments,
            UserSessionRepository sessions,
            UserTokenRepository links,
            PasswordService passwords,
            UserAccessPolicy policy,
            UnitDirectory units,
            AuditTrail audit,
            EntityManager entityManager) {
        this.users = users;
        this.assignments = assignments;
        this.sessions = sessions;
        this.links = links;
        this.passwords = passwords;
        this.policy = policy;
        this.units = units;
        this.audit = audit;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserDtos.UserResponse> list(UserFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope("user:read");
        Page<AppUser> found = users.findAll(filter.toSpecification(scope), PageRequest.of(page, size, BY_NAME));
        Map<UUID, Set<UserDtos.RoleInUnit>> roles = assignments
                .findByUserIdIn(found.map(AppUser::getId).getContent())
                .stream()
                .collect(Collectors.groupingBy(
                        RoleAssignment::getUserId, Collectors.mapping(UserService::toRole, Collectors.toSet())));
        Map<UUID, UnitSummary> unitsById =
                unitsOf(roles.values().stream().flatMap(Set::stream).toList());
        return PageResponse.of(
                found, user -> toResponse(user, roles.getOrDefault(user.getId(), Set.of()), unitsById));
    }

    @Transactional(readOnly = true)
    public UserDtos.UserResponse get(UUID id) {
        CurrentUser.requireScope("user:read");
        AppUser user = users.findById(id).orElseThrow(UserService::notFound);
        Set<UserDtos.RoleInUnit> roles = rolesOf(id);
        if (!policy.canSee(roles)) {
            throw notFound();
        }
        return toResponse(user, roles);
    }

    @Transactional
    public UserDtos.UserResponse create(UserDtos.CreateUserRequest request) {
        policy.requireGrant(request.roles());
        requireValid(request.roles(), Set.of());
        String email = request.email().strip();
        requireFreeEmail(email, null);

        AppUser user = users.saveAndFlush(new AppUser(request.name().strip(), email, request.phone()));
        UUID id = user.getId();
        request.roles().forEach(role -> assignments.save(new RoleAssignment(id, role.role(), role.unitId())));
        audit.record(new AuditEntry(
                "user.created", "user", id, singleUnit(request.roles()), rolesChange(Set.of(), request.roles())));
        return toResponse(user, request.roles());
    }

    @Transactional
    public UserDtos.UserResponse update(UUID id, UserDtos.UpdateUserRequest request) {
        AppUser user = users.findById(id).orElseThrow(UserService::notFound);
        Set<UserDtos.RoleInUnit> roles = requireManageable(id);
        user.requireVersion(request.version());
        Map<String, Object> before = state(user);
        boolean wasActive = user.isActive();

        if (request.email() != null) {
            String email = request.email().strip();
            requireFreeEmail(email, id);
            user.changeEmail(email);
        }
        String phone = request.phone() == null ? user.getPhone() : request.phone();
        user.updateProfile(
                request.name() == null ? user.getName() : request.name().strip(),
                phone == null || phone.isEmpty() ? null : phone);
        if (request.active() != null) {
            if (wasActive && !request.active()) {
                if (isAdmin(roles)) {
                    requireAnotherAdmin(id);
                }
                sessions.revokeAll(id, null);
                links.invalidateOpen(id);
            }
            user.setActive(request.active());
        }
        users.flush();

        Map<String, AuditEntry.Change> changes =
                AuditChanges.withoutValues(AuditChanges.between(before, state(user)));
        if (wasActive != user.isActive()) {
            changes.put("active", new AuditEntry.Change(wasActive, user.isActive()));
        }
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("user.updated", "user", id, singleUnit(roles), changes));
        }
        return toResponse(user, roles);
    }

    @Transactional
    public UserDtos.UserResponse updateRoles(UUID id, UserDtos.UpdateRolesRequest request) {
        AppUser user = users.findById(id).orElseThrow(UserService::notFound);
        Set<UserDtos.RoleInUnit> before = requireManageable(id);
        user.requireVersion(request.version());
        policy.requireGrant(request.roles());
        requireValid(request.roles(), before);
        if (before.equals(request.roles())) {
            return toResponse(user, before);
        }
        if (isAdmin(before) && !isAdmin(request.roles())) {
            requireAnotherAdmin(id);
        }

        // Aumenta a versão mesmo que só os perfis mudem, para que duas edições simultâneas não se sobreponham.
        entityManager.lock(user, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        assignments.deleteAll(assignments.findByUserId(id).stream()
                .filter(assignment -> !request.roles().contains(toRole(assignment)))
                .toList());
        request.roles().stream()
                .filter(role -> !before.contains(role))
                .forEach(role -> assignments.save(new RoleAssignment(id, role.role(), role.unitId())));
        assignments.flush();
        Set<UserDtos.RoleInUnit> everyRole = new HashSet<>(before);
        everyRole.addAll(request.roles());
        audit.record(new AuditEntry(
                "user.roles_changed", "user", id, singleUnit(everyRole), rolesChange(before, request.roles())));
        return toResponse(user, request.roles());
    }

    @Transactional
    public UserDtos.AccessLinkResponse issueAccessLink(UUID id) {
        AppUser user = users.findById(id).orElseThrow(UserService::notFound);
        Set<UserDtos.RoleInUnit> roles = requireManageable(id);
        if (!user.isActive()) {
            throw ApiException.conflict("Reative o usuário antes de gerar um link.");
        }
        PasswordService.IssuedLink link = passwords.issueLink(id, singleUnit(roles));
        return new UserDtos.AccessLinkResponse(link.token(), link.expiresAt());
    }

    /** Quem não pode nem ver o usuário recebe "não encontrado", para não confirmar que ele existe. */
    private Set<UserDtos.RoleInUnit> requireManageable(UUID id) {
        CurrentUser.requireScope("user:manage");
        Set<UserDtos.RoleInUnit> roles = rolesOf(id);
        if (!policy.canSee(roles) && !policy.canManage(id, roles)) {
            throw notFound();
        }
        policy.requireManage(id, roles);
        return roles;
    }

    private void requireValid(Set<UserDtos.RoleInUnit> roles, Set<UserDtos.RoleInUnit> current) {
        if (roles.stream().anyMatch(role -> role.role().isCompanyWide() && role.unitId() != null)) {
            throw new ApiException(
                    ErrorCode.INVALID_REQUEST, "Os perfis Administrador e Cliente valem em todas as unidades.");
        }
        List<UserDtos.RoleInUnit> added =
                roles.stream().filter(role -> !current.contains(role)).toList();
        Map<UUID, UnitSummary> found = unitsOf(added);
        boolean everyUnitIsActive = added.stream()
                .map(UserDtos.RoleInUnit::unitId)
                .filter(Objects::nonNull)
                .allMatch(unitId -> found.containsKey(unitId) && found.get(unitId).active());
        if (!everyUnitIsActive) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Escolha uma unidade ativa.");
        }
    }

    private void requireFreeEmail(String email, UUID ownId) {
        users.findByEmail(email).filter(other -> !other.getId().equals(ownId)).ifPresent(other -> {
            throw ApiException.conflict("Já existe um usuário com este e-mail.");
        });
    }

    private void requireAnotherAdmin(UUID id) {
        assignments.lockAdmins();
        if (assignments.countOtherActiveAdmins(id) == 0) {
            throw ApiException.conflict("A empresa precisa de pelo menos um administrador ativo.");
        }
    }

    private Set<UserDtos.RoleInUnit> rolesOf(UUID userId) {
        return assignments.findByUserId(userId).stream().map(UserService::toRole).collect(Collectors.toSet());
    }

    private Map<UUID, UnitSummary> unitsOf(Collection<UserDtos.RoleInUnit> roles) {
        Set<UUID> ids = roles.stream()
                .map(UserDtos.RoleInUnit::unitId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return units.findByIds(ids).stream().collect(Collectors.toMap(UnitSummary::id, Function.identity()));
    }

    private UserDtos.UserResponse toResponse(AppUser user, Set<UserDtos.RoleInUnit> roles) {
        return toResponse(user, roles, unitsOf(roles));
    }

    private UserDtos.UserResponse toResponse(
            AppUser user, Set<UserDtos.RoleInUnit> roles, Map<UUID, UnitSummary> unitsById) {
        List<UserDtos.UserRole> userRoles = roles.stream()
                .map(role -> new UserDtos.UserRole(
                        role.role(),
                        role.unitId(),
                        role.unitId() == null ? null : unitsById.get(role.unitId()).name()))
                .sorted(Comparator.comparing(UserDtos.UserRole::role)
                        .thenComparing(UserDtos.UserRole::unitName, Comparator.nullsFirst(String::compareTo)))
                .toList();
        return new UserDtos.UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                user.getPasswordHash() != null,
                policy.canManage(user.getId(), roles),
                userRoles,
                user.getVersion(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }

    private static Map<String, Object> state(AppUser user) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", user.getName());
        state.put("email", user.getEmail());
        state.put("phone", user.getPhone());
        return state;
    }

    private static Map<String, AuditEntry.Change> rolesChange(
            Set<UserDtos.RoleInUnit> before, Set<UserDtos.RoleInUnit> after) {
        return Map.of("roles", new AuditEntry.Change(before, after));
    }

    /** Se tudo acontece em uma só unidade, o registro pertence a ela e o gerente de lá pode consultá-lo. */
    private static UUID singleUnit(Set<UserDtos.RoleInUnit> roles) {
        Set<UUID> ids = roles.stream().map(UserDtos.RoleInUnit::unitId).collect(Collectors.toCollection(HashSet::new));
        return ids.size() == 1 ? ids.iterator().next() : null;
    }

    private static boolean isAdmin(Set<UserDtos.RoleInUnit> roles) {
        return roles.stream().anyMatch(role -> role.role() == RoleCode.ADMIN);
    }

    private static UserDtos.RoleInUnit toRole(RoleAssignment assignment) {
        return new UserDtos.RoleInUnit(assignment.getRole(), assignment.getUnitId());
    }

    private static ApiException notFound() {
        return ApiException.notFound("Usuário não encontrado.");
    }
}
