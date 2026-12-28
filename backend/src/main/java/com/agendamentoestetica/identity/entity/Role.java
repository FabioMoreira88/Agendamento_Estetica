package com.agendamentoestetica.identity.entity;

import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Version;
import java.util.HashSet;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

@Entity
public class Role {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private RoleCode code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private boolean editable;

    @Version
    private long version;

    @ElementCollection
    @CollectionTable(name = "role_permission", joinColumns = @JoinColumn(name = "role_code"))
    @Column(name = "permission_code")
    private Set<String> permissions = new HashSet<>();

    protected Role() {}

    public void requireVersion(long expected) {
        if (version != expected) {
            throw ApiException.staleVersion();
        }
    }

    public void replacePermissions(Set<String> replacement) {
        permissions.retainAll(replacement);
        permissions.addAll(replacement);
    }

    public RoleCode getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isEditable() {
        return editable;
    }

    public long getVersion() {
        return version;
    }

    public SortedSet<String> getPermissions() {
        return new TreeSet<>(permissions);
    }
}
