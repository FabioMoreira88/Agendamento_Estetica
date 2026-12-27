package com.agendamentoestetica.organization.internal;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Endereço brasileiro. Serve à API e ao banco porque é só um valor, sem identidade. */
@Embeddable
record Address(
        @Pattern(regexp = "\\d{5}-?\\d{3}", message = "deve ser um CEP com 8 dígitos") String postalCode,
        @Size(max = 200) String street,
        @Size(max = 20) String number,
        @Size(max = 100) String complement,
        @Size(max = 100) String district,
        @Size(max = 100) String city,
        @Pattern(regexp = "[A-Z]{2}", message = "deve ser a sigla do estado, como SP") String state) {}
