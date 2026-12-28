package com.agendamentoestetica.postalcode.controller;

import com.agendamentoestetica.postalcode.dto.PostalCodeDtos;
import com.agendamentoestetica.postalcode.service.PostalCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/postal-codes")
@Tag(name = "CEP")
public class PostalCodeController {

    private final PostalCodeService postalCodes;

    public PostalCodeController(PostalCodeService postalCodes) {
        this.postalCodes = postalCodes;
    }

    @GetMapping("/{postalCode}")
    @Operation(
            operationId = "findPostalCode",
            summary = "Ver o endereço de um CEP",
            description = "Para quem cadastra clientes ou unidades. Aceita o CEP com ou sem hífen")
    public PostalCodeDtos.Response find(@PathVariable String postalCode) {
        return postalCodes.find(postalCode);
    }
}
