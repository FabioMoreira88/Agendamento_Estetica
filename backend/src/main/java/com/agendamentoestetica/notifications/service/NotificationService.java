package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.notifications.mapper.NotificationMapper;
import com.agendamentoestetica.notifications.repository.NotificationDeliveryRepository;
import com.agendamentoestetica.notifications.repository.NotificationRepository;
import com.agendamentoestetica.notifications.specification.NotificationFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Histórico dos avisos e reenvio dos que falharam. */
@Service
public class NotificationService {

    private static final String READ = "notification:read";
    private static final String MANAGE = "notification:manage";

    private final NotificationRepository notifications;
    private final NotificationDeliveryRepository deliveries;
    private final NotificationMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public NotificationService(
            NotificationRepository notifications,
            NotificationDeliveryRepository deliveries,
            NotificationMapper mapper,
            UnitDirectory units,
            AuditTrail audit) {
        this.notifications = notifications;
        this.deliveries = deliveries;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDtos.Response> list(NotificationFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(READ);
        Page<Notification> found = notifications.findAll(
                filter.toSpecification(scope, units.findAll()),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        Map<UUID, NotificationDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, notification -> responses.get(notification.getId()));
    }

    @Transactional
    public NotificationDtos.Response retry(UUID id) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Notification notification = notifications
                .findById(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Aviso não encontrado."));
        Instant now = Instant.now();
        List<NotificationDelivery> failed = deliveries.findByNotificationForChange(id).stream()
                .filter(delivery -> NotificationMapper.isRetryable(delivery, notification, now))
                .sorted(Comparator.comparing(NotificationDelivery::getChannel))
                .toList();
        if (failed.isEmpty()) {
            throw ApiException.conflict("Só é possível reenviar um aviso que falhou e que ainda vale.");
        }
        failed.getFirst().retry(now);
        // Os outros continuam de reserva, para não saírem dois avisos iguais.
        failed.stream().skip(1).forEach(delivery -> delivery.skip(SkipReason.OTHER_CHANNEL, now));
        deliveries.flush();
        audit.record(new AuditEntry(
                "notification.retried", "notification", id, notification.getUnitId(), Map.of()));
        return mapper.toResponses(List.of(notification)).get(id);
    }
}
