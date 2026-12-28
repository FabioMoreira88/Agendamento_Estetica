package com.agendamentoestetica.notifications.enums;

import java.util.List;

/**
 * Os textos dos avisos. Nunca citam o serviço nem o nome do pacote: o aviso aparece na tela bloqueada, e o procedimento
 * é um dado sensível.
 *
 * <p>O WhatsApp só envia textos aprovados antes pela Meta. Para mudar um deles, mude também o nome do modelo, porque a
 * versão nova precisa de outra aprovação.
 */
public enum NotificationText {
    REQUESTED(
            "pedido_recebido_1",
            "Pedido de horário recebido",
            "Recebemos seu pedido de horário na unidade %s para %s. Avisaremos quando ele for confirmado.",
            Example.UNIT,
            Example.MOMENT),
    BOOKED(
            "horario_marcado_1",
            "Horário marcado",
            "Seu horário na unidade %s foi marcado para %s.",
            Example.UNIT,
            Example.MOMENT),
    CONFIRMED(
            "horario_confirmado_1",
            "Horário confirmado",
            "Seu horário na unidade %s está confirmado para %s.",
            Example.UNIT,
            Example.MOMENT),
    RESCHEDULED(
            "horario_alterado_1",
            "Horário alterado",
            "Seu horário na unidade %s mudou para %s.",
            Example.UNIT,
            Example.MOMENT),
    CANCELLED(
            "horario_cancelado_1",
            "Horário cancelado",
            "Seu horário de %s na unidade %s foi cancelado.",
            Example.MOMENT,
            Example.UNIT),
    REMINDER(
            "lembrete_horario_1",
            "Lembrete do seu horário",
            "Seu horário na unidade %s é %s.",
            Example.UNIT,
            Example.MOMENT),
    PAYMENT_RECEIVED(
            "pagamento_recebido_1",
            "Pagamento recebido",
            "A unidade %s recebeu seu pagamento de %s.",
            Example.UNIT,
            Example.MONEY),
    DEPOSIT_RECEIVED(
            "sinal_recebido_1",
            "Sinal recebido",
            "A unidade %s recebeu seu sinal de %s.",
            Example.UNIT,
            Example.MONEY),
    PAYMENT_PENDING(
            "pagamento_pendente_1",
            "Pagamento pendente",
            "Falta pagar %s da sua conta de %s na unidade %s.",
            Example.MONEY,
            Example.DAY,
            Example.UNIT),
    PACKAGE_EXPIRING(
            "pacote_vencendo_1",
            "Seu pacote está perto de vencer",
            "Seu pacote da unidade %s vale até %s e ainda tem %s.",
            Example.UNIT,
            Example.DAY,
            "3 sessões");

    private static final String GAP = "%s";

    private final String template;
    private final String title;
    private final String body;
    private final List<String> examples;

    NotificationText(String template, String title, String body, String... examples) {
        this.template = template;
        this.title = title;
        this.body = body;
        this.examples = List.of(examples);
    }

    public String title() {
        return title;
    }

    public String body(List<String> values) {
        return body.formatted(values.toArray());
    }

    public String template() {
        return template;
    }

    /** O texto como a Meta o aprova. A primeira lacuna é o nome do cliente. */
    public String templateBody() {
        StringBuilder text = new StringBuilder("Olá, {{1}}. ").append(body);
        for (int gap = 2, at = text.indexOf(GAP); at >= 0; gap++, at = text.indexOf(GAP)) {
            text.replace(at, at + GAP.length(), "{{" + gap + "}}");
        }
        return text.append(" Em caso de dúvida ou mudança, fale com a unidade.").toString();
    }

    public List<String> examples() {
        return examples;
    }

    /** Para a revisão da Meta e para mostrar o texto na tela. */
    private static final class Example {
        static final String UNIT = "Centro";
        static final String MOMENT = "sexta-feira, 9 de outubro, às 14:00";
        static final String DAY = "9 de outubro";
        static final String MONEY = "R$ 150,00";
    }
}
