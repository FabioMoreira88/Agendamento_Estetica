package com.agendamentoestetica.packages.mapper;

import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.dto.TemplateDtos;
import com.agendamentoestetica.packages.entity.PackageTemplate;
import com.agendamentoestetica.packages.entity.TemplateItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TemplateMapper {

    private final ServiceCatalog catalog;
    private final UnitDirectory units;

    public TemplateMapper(ServiceCatalog catalog, UnitDirectory units) {
        this.catalog = catalog;
        this.units = units;
    }

    public List<TemplateDtos.Response> toResponses(List<PackageTemplate> templates) {
        Map<UUID, BookableService> services = catalog
                .findBookable(templates.stream()
                        .flatMap(template -> template.getItems().stream())
                        .map(TemplateItem::getServiceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(BookableService::id, Function.identity()));
        Map<UUID, UnitSummary> owners =
                units.findByIds(templates.stream().map(PackageTemplate::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        return templates.stream()
                .map(template -> new TemplateDtos.Response(
                        template.getId(),
                        owners.get(template.getUnitId()),
                        template.getName(),
                        template.getValidityDays(),
                        template.getItems().stream()
                                .map(item -> toItem(item, services.get(item.getServiceId())))
                                .toList(),
                        template.getPrice(),
                        template.getItems().stream()
                                .map(item -> services.get(item.getServiceId())
                                        .price()
                                        .multiply(BigDecimal.valueOf(item.getSessions())))
                                .reduce(BigDecimal.ZERO, BigDecimal::add),
                        template.isActive()
                                && owners.get(template.getUnitId()).active()
                                && template.getItems().stream()
                                        .allMatch(item ->
                                                services.get(item.getServiceId()).active()),
                        template.isActive(),
                        template.getVersion()))
                .toList();
    }

    private static TemplateDtos.ItemResponse toItem(TemplateItem item, BookableService service) {
        return new TemplateDtos.ItemResponse(
                new ServiceSummary(service.id(), service.name(), service.active()),
                item.getSessions(),
                item.getPrice());
    }
}
