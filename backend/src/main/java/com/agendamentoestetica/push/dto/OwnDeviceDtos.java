package com.agendamentoestetica.push.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public final class OwnDeviceDtos {

    private OwnDeviceDtos() {}

    @Schema(name = "RegisterMyDeviceRequest")
    public record RegisterRequest(
            @Schema(description = "O endereço que o Expo deu a este celular")
                    @NotNull
                    @Pattern(regexp = "Expo(nent)?PushToken\\[[\\w-]{1,100}]", message = "não é de um celular")
                    String token) {

        @Override
        public String toString() {
            return "RegisterRequest[***]";
        }
    }
}
