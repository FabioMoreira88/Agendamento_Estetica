package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class UserDirectoryService implements UserDirectory {

    private final AppUserRepository users;
    private final RoleAssignmentRepository assignments;
    private final UserAccessPolicy policy;

    UserDirectoryService(AppUserRepository users, RoleAssignmentRepository assignments, UserAccessPolicy policy) {
        this.users = users;
        this.assignments = assignments;
        this.policy = policy;
    }

    @Override
    public List<UserSummary> findByIds(Collection<UUID> ids) {
        return users.findAllById(ids).stream()
                .map(UserDirectoryService::toSummary)
                .toList();
    }

    @Override
    public Optional<UserSummary> findVisibleStaff(UUID id) {
        List<UserDtos.RoleInUnit> roles = assignments.findByUserId(id).stream()
                .map(assignment -> new UserDtos.RoleInUnit(assignment.getRole(), assignment.getUnitId()))
                .toList();
        boolean staff = roles.stream().anyMatch(role -> role.role() != RoleCode.CLIENT);
        return staff && policy.canSee(roles)
                ? users.findById(id).filter(AppUser::isActive).map(UserDirectoryService::toSummary)
                : Optional.empty();
    }

    private static UserSummary toSummary(AppUser user) {
        return new UserSummary(user.getId(), user.getName());
    }
}
