package com.agendamentoestetica.organization.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.dto.UnitImageDtos;
import com.agendamentoestetica.organization.entity.UnitImage;
import com.agendamentoestetica.organization.repository.UnitImageRepository;
import com.agendamentoestetica.organization.repository.UnitRepository;
import com.agendamentoestetica.organization.validation.PngImage;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnitImageService {

    private final UnitImageRepository images;
    private final UnitRepository units;
    private final AuditTrail audit;

    public UnitImageService(UnitImageRepository images, UnitRepository units, AuditTrail audit) {
        this.images = images;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UnitImageDtos.Response> list() {
        return images.findSummaries();
    }

    @Transactional(readOnly = true)
    public byte[] content(UUID id) {
        return images.findById(id).orElseThrow(UnitImageService::notFound).getContent();
    }

    /** @param unitId nulo para a imagem da empresa */
    @Transactional
    public UnitImageDtos.Response replace(UUID unitId, byte[] content) {
        if (!PngImage.isValid(content)) {
            throw ApiException.invalid("Envie uma imagem PNG de até 2 MB e 2000 pixels de lado.");
        }
        if (unitId != null && !units.existsById(unitId)) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        images.findByUnit(unitId).ifPresent(images::delete);
        images.flush();
        UnitImage image = images.saveAndFlush(new UnitImage(unitId, content));
        record(unitId, "image_changed");
        return new UnitImageDtos.Response(image.getId(), unitId);
    }

    @Transactional
    public void remove(UUID id) {
        UnitImage image = images.findById(id).orElseThrow(UnitImageService::notFound);
        images.delete(image);
        record(image.getUnitId(), "image_removed");
    }

    private void record(UUID unitId, String action) {
        String type = unitId == null ? "company" : "unit";
        audit.record(new AuditEntry(type + "." + action, type, unitId, unitId, Map.of()));
    }

    private static ApiException notFound() {
        return ApiException.notFound("Imagem não encontrada.");
    }
}
