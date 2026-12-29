package com.agendamentoestetica.shared.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.stream.Stream;

/** Endereço brasileiro. Serve à API e ao banco porque é só um valor, sem identidade. */
@Embeddable
public record Address(
        @Pattern(regexp = "\\d{5}-?\\d{3}", message = "deve ser um CEP com 8 dígitos") String postalCode,
        @Size(max = 200) String street,
        @Size(max = 20) String number,
        @Size(max = 100) String complement,
        @Size(max = 100) String district,
        @Size(max = 100) String city,
        @Pattern(regexp = "[A-Z]{2}", message = "deve ser a sigla do estado, como SP") String state) {

    /** O CEP chega com ou sem o traço e fica só com os números. */
    public Address {
        postalCode = postalCode == null ? null : postalCode.replace("-", "");
    }

    /** Se nenhum campo foi preenchido. */
    @JsonIgnore
    public boolean isBlank() {
        return Stream.of(postalCode, street, number, complement, district, city, state)
                .allMatch(field -> field == null || field.isBlank());
    }
}
