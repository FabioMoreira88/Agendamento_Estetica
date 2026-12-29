package com.agendamentoestetica.organization.controller;

import com.agendamentoestetica.organization.dto.UnitImageDtos;
import com.agendamentoestetica.organization.service.UnitImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(UnitImageController.PATH)
@Tag(name = "Imagens das unidades")
public class UnitImageController {

    static final String PATH = "/api/v1/unit-images";

    private final UnitImageService images;

    public UnitImageController(UnitImageService images) {
        this.images = images;
    }

    @GetMapping
    @Operation(operationId = "listUnitImages", summary = "Listar as unidades que têm imagem")
    public List<UnitImageDtos.Response> list() {
        return images.list();
    }

    /** Público, porque a página pede a imagem sem o token. Ela é a marca do estabelecimento, não um dado pessoal. */
    @GetMapping(path = "/{id}", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(operationId = "getUnitImage", summary = "Baixar uma imagem")
    public ResponseEntity<byte[]> content(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .contentType(MediaType.IMAGE_PNG)
                .body(images.content(id));
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('unit:manage')")
    @Operation(
            operationId = "replaceUnitImage",
            summary = "Definir a imagem de uma unidade",
            description = "Sem a unidade, define a imagem da empresa. Só PNG, com até 2 MB e 2000 pixels de lado")
    public UnitImageDtos.Response replace(
            @RequestParam(required = false) UUID unitId, @RequestPart MultipartFile file) throws IOException {
        return images.replace(unitId, file.getBytes());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('unit:manage')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "removeUnitImage", summary = "Remover uma imagem")
    public void remove(@PathVariable UUID id) {
        images.remove(id);
    }
}
