package com.agendamentoestetica.organization.entity;

import com.agendamentoestetica.shared.PhoneFormat;
import com.agendamentoestetica.shared.entity.Address;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;

@Entity
public class Unit extends BaseEntity {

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

    public Unit(String name, String phone, String timeZone, Address address) {
        this.name = name;
        this.phone = PhoneFormat.normalize(phone);
        this.timeZone = timeZone;
        this.address = address;
    }

    public void update(String name, String phone, String timeZone, Address address, boolean active) {
        this.name = name;
        this.phone = PhoneFormat.normalize(phone);
        this.timeZone = timeZone;
        this.address = address;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public Address getAddress() {
        return address;
    }

    public boolean isActive() {
        return active;
    }
}
