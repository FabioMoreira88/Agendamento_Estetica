package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.audit.EntityNames;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class UserNames implements EntityNames {

    private final AppUserRepository users;

    UserNames(AppUserRepository users) {
        this.users = users;
    }

    @Override
    public String entityType() {
        return "user";
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return users.findAllById(ids).stream().collect(Collectors.toMap(AppUser::getId, AppUser::getName));
    }
}
