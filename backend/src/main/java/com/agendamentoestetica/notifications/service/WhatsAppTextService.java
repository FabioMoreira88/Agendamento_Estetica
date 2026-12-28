package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.enums.NotificationText;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.whatsapp.TemplateReview;
import com.agendamentoestetica.whatsapp.TemplateText;
import com.agendamentoestetica.whatsapp.WhatsApp;
import com.agendamentoestetica.whatsapp.enums.TemplateStatus;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Leva os textos dos avisos para a aprovação da Meta, que vale para a empresa inteira. */
@Service
public class WhatsAppTextService {

    /** A Meta aceita até 60 caracteres. */
    private static final String FOOTER = "Aviso automático. Responda SAIR para não receber mais.";

    private static final String EXAMPLE_NAME = "Clara";

    private final WhatsApp whatsApp;
    private final AuditTrail audit;

    public WhatsAppTextService(WhatsApp whatsApp, AuditTrail audit) {
        this.whatsApp = whatsApp;
        this.audit = audit;
    }

    public List<NotificationDtos.TextResponse> list() {
        requireCompanyScope();
        Map<String, TemplateReview> reviews = whatsApp.findReviews();
        return Arrays.stream(NotificationText.values())
                .map(text -> toResponse(text, reviews.get(text.template())))
                .toList();
    }

    /** Só os que a Meta ainda não conhece, então pode ser repetido se parar no meio. */
    @Transactional
    public List<NotificationDtos.TextResponse> submit() {
        requireCompanyScope();
        Map<String, TemplateReview> reviews = whatsApp.findReviews();
        List<NotificationText> missing = Arrays.stream(NotificationText.values())
                .filter(text -> !reviews.containsKey(text.template()))
                .toList();
        if (missing.isEmpty()) {
            throw ApiException.conflict("Todos os textos já foram enviados para aprovação.");
        }
        whatsApp.subscribe();
        for (NotificationText text : missing) {
            List<String> examples = new ArrayList<>(text.examples());
            examples.addFirst(EXAMPLE_NAME);
            whatsApp.submit(new TemplateText(text.template(), text.templateBody(), examples, FOOTER));
        }
        audit.record(new AuditEntry("notification.texts_submitted", "notification", null, null, Map.of()));
        return list();
    }

    private static NotificationDtos.TextResponse toResponse(NotificationText text, TemplateReview review) {
        return new NotificationDtos.TextResponse(
                text.title(),
                text.body(text.examples()),
                review == null ? TemplateStatus.NOT_SENT : review.status(),
                review != null && review.marketing());
    }

    private static void requireCompanyScope() {
        if (!CurrentUser.requireScope("notification:manage").everywhere()) {
            throw ApiException.forbidden("Os textos valem para todas as unidades. Peça a quem administra a empresa.");
        }
    }
}
