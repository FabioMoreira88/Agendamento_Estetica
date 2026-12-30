package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.dto.AccessGrant;
import com.agendamentoestetica.identity.dto.ProfileDtos;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.organization.CompanySettings;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final AppUserRepository users;
    private final AccessReader access;
    private final AuditTrail audit;
    private final UnitDirectory units;
    private final CompanySettings company;

    public ProfileService(
            AppUserRepository users,
            AccessReader access,
            AuditTrail audit,
            UnitDirectory units,
            CompanySettings company) {
        this.users = users;
        this.access = access;
        this.audit = audit;
        this.units = units;
        this.company = company;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.Profile get(UUID userId) {
        return toProfile(users.findById(userId).orElseThrow());
    }

    @Transactional
    public ProfileDtos.Profile update(UUID userId, ProfileDtos.UpdateProfileRequest request) {
        AppUser user = users.findById(userId).orElseThrow();
        user.requireVersion(request.version());
        Map<String, Object> before = state(user);

        String phone = request.phone() == null ? user.getPhone() : request.phone();
        user.updateProfile(
                request.name() == null ? user.getName() : request.name().strip(),
                phone == null || phone.isEmpty() ? null : phone);
        users.flush();

        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(user));
        if (!changes.isEmpty()) {
            audit.record(
                    new AuditEntry("user.updated", "user", userId, null, AuditChanges.withoutValues(changes)));
        }
        return toProfile(user);
    }

    private ProfileDtos.Profile toProfile(AppUser user) {
        List<AccessGrant> grants = access.forUser(user.getId());
        return new ProfileDtos.Profile(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getVersion(),
                grants,
                unitsOf(grants),
                company.hasCommissions());
    }

    private List<UnitSummary> unitsOf(List<AccessGrant> grants) {
        // O cliente vê os próprios agendamentos em qualquer unidade, mas só atua nelas se o perfil dele tiver permissões.
        List<AccessGrant> staff = grants.stream()
                .filter(grant -> grant.role() != RoleCode.CLIENT || !grant.permissions().isEmpty())
                .toList();
        if (staff.stream().anyMatch(grant -> grant.unitId() == null)) {
            return units.findActive();
        }
        Set<UUID> ids = staff.stream().map(AccessGrant::unitId).collect(Collectors.toSet());
        return units.findByIds(ids).stream().filter(UnitSummary::active).toList();
    }

    private static Map<String, Object> state(AppUser user) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", user.getName());
        state.put("phone", user.getPhone());
        return state;
    }
}
