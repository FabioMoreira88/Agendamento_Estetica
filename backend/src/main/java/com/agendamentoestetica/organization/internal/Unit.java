package com.agendamentoestetica.organization.internal;

import com.agendamentoestetica.shared.Address;
import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;

@Entity
class Unit extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    private String phone;

    @Column(nullable = false)
    private String timeZone;

    @Embedded
    @AttributeOverride(name = "postalCode", column = @Column(name = "address_postal_code"))
    @AttributeOverride(name = "street", column = @Column(name = "address_street"))
    @AttributeOverride(name = "number", column = @Column(name = "address_number"))
    @AttributeOverride(name = "complement", column = @Column(name = "address_complement"))
    @AttributeOverride(name = "district", column = @Column(name = "address_district"))
    @AttributeOverride(name = "city", column = @Column(name = "address_city"))
    @AttributeOverride(name = "state", column = @Column(name = "address_state"))
    private Address address;

    @Column(nullable = false)
    private boolean active = true;

    protected Unit() {}

    Unit(String name, String phone, String timeZone, Address address) {
        this.name = name;
        this.phone = phone;
        this.timeZone = timeZone;
        this.address = address;
    }

    void update(String name, String phone, String timeZone, Address address, boolean active) {
        this.name = name;
        this.phone = phone;
        this.timeZone = timeZone;
        this.address = address;
        this.active = active;
    }

    String getName() {
        return name;
    }

    String getPhone() {
        return phone;
    }

    String getTimeZone() {
        return timeZone;
    }

    Address getAddress() {
        return address;
    }

    boolean isActive() {
        return active;
    }
}
