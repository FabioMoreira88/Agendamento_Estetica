package com.agendamentoestetica.postalcode.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;

public final class PostalCodeDtos {

    private PostalCodeDtos() {}

    /** Cidades pequenas têm um CEP só, sem rua nem bairro. */
    @Schema(name = "PostalCodeAddress")
    public record Response(
            @Schema(description = "Vazio quando o CEP vale para a cidade inteira") String street,
            @Schema(description = "Vazio quando o CEP vale para a cidade inteira") String district,
            @Schema(requiredMode = REQUIRED) String city,
            @Schema(requiredMode = REQUIRED, description = "A sigla, como SP") String state) {}
}
