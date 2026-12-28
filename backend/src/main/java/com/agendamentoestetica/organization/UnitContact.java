package com.agendamentoestetica.organization;

import com.agendamentoestetica.shared.entity.Address;
import java.util.UUID;

/** Como o cliente chega à unidade ou fala com ela. */
public record UnitContact(UUID unitId, String phone, Address address) {}
