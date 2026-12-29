package com.agendamentoestetica.identity.entity;

import com.agendamentoestetica.shared.PhoneFormat;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class AppUser extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "citext")
    private String email;

    private String phone;

    private String passwordHash;

    @Column(nullable = false)
    private boolean active = true;

    protected AppUser() {}

    public AppUser(String name, String email, String phone) {
        this.name = name;
        this.email = email;
        this.phone = PhoneFormat.normalize(phone);
    }

    public void updateProfile(String name, String phone) {
        this.name = name;
        this.phone = PhoneFormat.normalize(phone);
    }

    public void changeEmail(String email) {
        this.email = email;
    }

    /** Apaga os dados pessoais e impede o acesso. O e-mail fica livre para outra conta. */
    public void close() {
        name = "Conta excluída";
        email = "excluida-" + getId() + "@conta.invalid";
        phone = null;
        passwordHash = null;
        active = false;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }
}
