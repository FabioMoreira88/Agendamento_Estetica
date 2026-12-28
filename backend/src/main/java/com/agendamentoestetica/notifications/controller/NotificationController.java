package com.agendamentoestetica.notifications.controller;

import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.service.NotificationService;
import com.agendamentoestetica.notifications.service.NotificationSettingService;
import com.agendamentoestetica.notifications.specification.NotificationFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Avisos")
public class NotificationController {

    private final NotificationService notifications;
    private final NotificationSettingService settings;

    public NotificationController(NotificationService notifications, NotificationSettingService settings) {
        this.notifications = notifications;
        this.settings = settings;
    }

    @GetMapping("/notifications")
    @Operation(operationId = "listNotifications", summary = "Listar os avisos aos clientes, do mais novo")
    public PageResponse<NotificationDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) NotificationType type,
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notifications.list(new NotificationFilter(unitId, clientId, type, status, from, to), page, size);
    }

    @PostMapping("/notifications/{id}/retry")
    @Operation(operationId = "retryNotification", summary = "Reenviar um aviso que falhou")
    public NotificationDtos.Response retry(@PathVariable UUID id) {
        return notifications.retry(id);
    }

    @GetMapping("/notification-settings")
    @Operation(operationId = "listNotificationSettings", summary = "Ver o que cada unidade avisa aos clientes")
    public List<NotificationDtos.SettingResponse> listSettings() {
        return settings.list();
    }

    @PutMapping("/notification-settings/{unitId}")
    @Operation(
            operationId = "changeNotificationSetting",
            summary = "Mudar o que uma unidade avisa aos clientes",
            description = "Vale para os próximos avisos")
    public NotificationDtos.SettingResponse changeSetting(
            @PathVariable UUID unitId, @Valid @RequestBody NotificationDtos.SettingRequest request) {
        return settings.change(unitId, request);
    }
}
