package com.agendamentoestetica.stock.dto;

import com.agendamentoestetica.stock.enums.MeasureUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {}

    @Schema(name = "CreateProductCategoryRequest")
    public record CreateCategoryRequest(@NotBlank @Size(max = 80) String name) {}

    @Schema(name = "UpdateProductCategoryRequest", description = "Substitui todos os campos")
    public record UpdateCategoryRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotBlank @Size(max = 80) String name,
            @NotNull Boolean active) {}

    @Schema(name = "ProductCategory")
    public record CategoryResponse(@Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "CreateProductRequest")
    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @NotNull UUID categoryId,
            @NotNull MeasureUnit measure,
            @NotNull @Schema(description = "Se cada entrada precisa informar a validade") Boolean tracksLots) {}

    @Schema(name = "UpdateProductRequest", description = "Substitui todos os campos")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotBlank @Size(max = 120) String name,
            @NotNull UUID categoryId,
            @NotNull @Schema(description = "Não muda depois da primeira movimentação") MeasureUnit measure,
            @NotNull @Schema(description = "Se cada entrada precisa informar a validade") Boolean tracksLots,
            @NotNull Boolean active) {}

    @Schema(name = "ProductCategorySummary")
    public record CategorySummary(@Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "Product")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CategorySummary category,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MeasureUnit measure,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean tracksLots,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "ServiceProductsRequest", description = "Substitui a lista inteira")
    public record ServiceProductsRequest(
            @NotNull @Size(max = 30) List<@Valid @NotNull ServiceProductRequest> items) {}

    @Schema(name = "ServiceProductRequest")
    public record ServiceProductRequest(
            @NotNull UUID productId,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity) {}

    @Schema(name = "ServiceProduct")
    public record ServiceProductResponse(@Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response product,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity) {}
}
