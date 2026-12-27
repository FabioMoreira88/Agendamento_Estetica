package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProfileService {

    private final AppUserRepository users;
    private final AccessReader access;
    private final AuditTrail audit;

    ProfileService(AppUserRepository users, AccessReader access, AuditTrail audit) {
        this.users = users;
        this.access = access;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    ProfileDtos.Profile get(UUID userId) {
        return toProfile(users.findById(userId).orElseThrow());
    }

    @Transactional
    ProfileDtos.Profile update(UUID userId, ProfileDtos.UpdateProfileRequest request) {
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
        return new ProfileDtos.Profile(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getVersion(),
                access.forUser(user.getId()));
    }

    private static Map<String, Object> state(AppUser user) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", user.getName());
        state.put("phone", user.getPhone());
        return state;
    }
}
