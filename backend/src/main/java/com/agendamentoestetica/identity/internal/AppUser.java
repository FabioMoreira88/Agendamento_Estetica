package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
class AppUser extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "citext")
    private String email;

    private String phone;

    private String passwordHash;

    @Column(nullable = false)
    private boolean active = true;

    protected AppUser() {}

    AppUser(String name, String email, String phone) {
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    void updateProfile(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    void changeEmail(String email) {
        this.email = email;
    }

    void setActive(boolean active) {
        this.active = active;
    }

    void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    String getName() {
        return name;
    }

    String getEmail() {
        return email;
    }

    String getPhone() {
        return phone;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    boolean isActive() {
        return active;
    }
}
