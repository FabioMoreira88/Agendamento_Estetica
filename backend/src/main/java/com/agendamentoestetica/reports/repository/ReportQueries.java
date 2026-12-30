package com.agendamentoestetica.reports.repository;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import com.agendamentoestetica.reports.enums.ReportFilterKind;
import com.agendamentoestetica.reports.enums.ReportType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Relatórios que existem, com o que cada um mostra e exige. As consultas ficam em {@code resources/reports}, e o fluxo
 * de caixa vem do módulo financeiro.
 */
public final class ReportQueries {

    private static final ReportQuery REVENUE = new ReportQuery(
            ReportType.REVENUE,
            "Faturamento",
            "O que foi atendido em cada dia, com o mesmo cálculo dos indicadores",
            List.of("cash-flow:manage"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.PROFESSIONAL, ReportFilterKind.SERVICE),
            List.of(
                    date("Dia"),
                    text("Unidade"),
                    sum("Atendimentos", ReportColumnKind.QUANTITY),
                    sum("Serviços", ReportColumnKind.MONEY),
                    sum("Sessões de pacote", ReportColumnKind.MONEY),
                    sum("Sinais retidos", ReportColumnKind.MONEY),
                    sum("Descontos", ReportColumnKind.MONEY),
                    sum("Faturamento", ReportColumnKind.MONEY)));

    private static final ReportQuery CASH_FLOW = new ReportQuery(
            ReportType.CASH_FLOW,
            "Fluxo de caixa",
            "O dinheiro que entrou e saiu em cada dia, e o que ainda deve entrar e sair",
            List.of("cash-flow:manage"),
            EnumSet.of(ReportFilterKind.PERIOD),
            List.of(
                    date("Dia"),
                    sum("Entrou", ReportColumnKind.MONEY),
                    sum("Saiu", ReportColumnKind.MONEY),
                    sum("Deve entrar", ReportColumnKind.MONEY),
                    sum("Deve sair", ReportColumnKind.MONEY),
                    money("Saldo")));

    private static final ReportQuery PAYABLES = new ReportQuery(
            ReportType.PAYABLES,
            "Contas a pagar",
            "As despesas que vencem no período, pagas ou não. As canceladas ficam fora",
            List.of("payable:manage"),
            EnumSet.of(ReportFilterKind.PERIOD),
            List.of(
                    date("Vencimento"),
                    text("Descrição"),
                    text("Categoria"),
                    text("Fornecedor"),
                    text("Unidade"),
                    text("Situação"),
                    sum("Valor", ReportColumnKind.MONEY),
                    date("Paga em"),
                    sum("Valor pago", ReportColumnKind.MONEY)));

    private static final ReportQuery RECEIVABLES = new ReportQuery(
            ReportType.RECEIVABLES,
            "Contas a receber",
            "O que os clientes devem hoje e as parcelas de cartão que ainda não caíram",
            List.of("cash-flow:manage"),
            EnumSet.of(ReportFilterKind.CLIENT),
            List.of(
                    text("Origem"),
                    text("Cliente"),
                    text("Unidade"),
                    date("Venda em"),
                    date("Previsto para"),
                    sum("Valor", ReportColumnKind.MONEY),
                    sum("Já recebido", ReportColumnKind.MONEY),
                    sum("Falta receber", ReportColumnKind.MONEY)));

    private static final ReportQuery PAYMENTS = new ReportQuery(
            ReportType.PAYMENTS,
            "Pagamentos",
            "O que os clientes pagaram, com sinais, estornos e créditos devolvidos",
            List.of("cash-flow:manage"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.CLIENT),
            List.of(
                    dateTime("Data"),
                    text("Cliente"),
                    text("Tipo"),
                    text("Forma"),
                    text("Unidade"),
                    sum("Valor", ReportColumnKind.MONEY)));

    private static final ReportQuery SERVICES_PERFORMED = new ReportQuery(
            ReportType.SERVICES_PERFORMED,
            "Serviços realizados",
            "Cada serviço dos atendimentos concluídos, avulso ou de pacote",
            List.of("sale:read"),
            EnumSet.allOf(ReportFilterKind.class),
            List.of(
                    date("Dia"),
                    text("Serviço"),
                    text("Profissional"),
                    text("Cliente"),
                    text("Unidade"),
                    text("Origem"),
                    sum("Preço", ReportColumnKind.MONEY),
                    sum("Desconto", ReportColumnKind.MONEY),
                    sum("Valor", ReportColumnKind.MONEY)));

    private static final ReportQuery SERVICE_PROFIT = new ReportQuery(
            ReportType.SERVICE_PROFIT,
            "Serviços mais rentáveis",
            "O que sobra de cada serviço depois do que ele custa",
            List.of("cash-flow:manage"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.SERVICE),
            List.of(
                    text("Serviço"),
                    sum("Quantidade", ReportColumnKind.QUANTITY),
                    sum("Faturamento", ReportColumnKind.MONEY),
                    commission("Comissões"),
                    sum("Produtos", ReportColumnKind.MONEY),
                    sum("Resultado", ReportColumnKind.MONEY),
                    percent("Margem")));

    private static final ReportQuery PROFESSIONALS = new ReportQuery(
            ReportType.PROFESSIONALS,
            "Profissionais",
            "Atendimentos, faltas e resultado de cada profissional",
            List.of("commission:manage"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.PROFESSIONAL),
            List.of(
                    text("Profissional"),
                    text("Unidade"),
                    sum("Concluídos", ReportColumnKind.QUANTITY),
                    sum("Faltas", ReportColumnKind.QUANTITY),
                    sum("Serviços", ReportColumnKind.QUANTITY),
                    sum("Faturamento", ReportColumnKind.MONEY),
                    money("Por atendimento"),
                    commission("Comissão")));

    private static final ReportQuery COMMISSIONS = new ReportQuery(
            ReportType.COMMISSIONS,
            "Comissões",
            "A comissão de cada serviço, o que já é devido e o que já foi pago",
            List.of("commission:manage"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.PROFESSIONAL, ReportFilterKind.SERVICE),
            List.of(
                    date("Dia"),
                    text("Profissional"),
                    text("Serviço"),
                    text("Unidade"),
                    text("Regra"),
                    sum("Base", ReportColumnKind.MONEY),
                    sum("Comissão", ReportColumnKind.MONEY),
                    sum("Já devida", ReportColumnKind.MONEY),
                    sum("Já paga", ReportColumnKind.MONEY)));

    private static final ReportQuery CLIENTS = new ReportQuery(
            ReportType.CLIENTS,
            "Clientes",
            "Quem foi atendido ou faltou no período, quanto consumiu e quanto deve hoje",
            List.of("client:read", "sale:read"),
            EnumSet.allOf(ReportFilterKind.class),
            List.of(
                    text("Cliente"),
                    text("Telefone"),
                    sum("Atendimentos", ReportColumnKind.QUANTITY),
                    sum("Faltas", ReportColumnKind.QUANTITY),
                    date("Última visita"),
                    sum("Consumo", ReportColumnKind.MONEY),
                    money("Por atendimento"),
                    sum("Deve hoje", ReportColumnKind.MONEY)));

    private static final ReportQuery APPOINTMENTS = new ReportQuery(
            ReportType.APPOINTMENTS,
            "Agendamentos",
            "Todos os horários marcados no período, em qualquer situação",
            List.of("appointment:read"),
            EnumSet.allOf(ReportFilterKind.class),
            List.of(
                    dateTime("Horário"),
                    text("Cliente"),
                    text("Serviços"),
                    text("Profissionais"),
                    text("Unidade"),
                    text("Situação"),
                    sum("Preço", ReportColumnKind.MONEY)));

    private static final ReportQuery CANCELLATIONS = new ReportQuery(
            ReportType.CANCELLATIONS,
            "Cancelamentos",
            "Os horários do período que foram cancelados, por quem e por quê",
            List.of("appointment:read"),
            EnumSet.allOf(ReportFilterKind.class),
            List.of(
                    dateTime("Horário"),
                    text("Cliente"),
                    text("Serviços"),
                    text("Profissionais"),
                    text("Unidade"),
                    dateTime("Cancelado em"),
                    text("Por"),
                    text("Motivo"),
                    sum("Preço", ReportColumnKind.MONEY)));

    private static final ReportQuery NO_SHOWS = new ReportQuery(
            ReportType.NO_SHOWS,
            "Faltas",
            "Os horários em que o cliente não apareceu",
            List.of("appointment:read"),
            EnumSet.allOf(ReportFilterKind.class),
            List.of(
                    dateTime("Horário"),
                    text("Cliente"),
                    text("Serviços"),
                    text("Profissionais"),
                    text("Unidade"),
                    text("Telefone"),
                    sum("Preço", ReportColumnKind.MONEY)));

    private static final ReportQuery PACKAGES = new ReportQuery(
            ReportType.PACKAGES,
            "Pacotes",
            "Os pacotes vendidos no período, com as sessões e o que falta pagar",
            List.of("package:sell"),
            EnumSet.of(ReportFilterKind.PERIOD, ReportFilterKind.CLIENT, ReportFilterKind.SERVICE),
            List.of(
                    date("Vendido em"),
                    text("Cliente"),
                    text("Pacote"),
                    text("Unidade"),
                    text("Situação"),
                    date("Validade"),
                    sum("Sessões", ReportColumnKind.QUANTITY),
                    sum("Usadas", ReportColumnKind.QUANTITY),
                    sum("Restantes", ReportColumnKind.QUANTITY),
                    sum("Total", ReportColumnKind.MONEY),
                    sum("Pago", ReportColumnKind.MONEY),
                    sum("Falta pagar", ReportColumnKind.MONEY)));

    private static final ReportQuery STOCK = new ReportQuery(
            ReportType.STOCK,
            "Estoque",
            "O saldo de hoje, o mínimo, o custo e a validade mais próxima de cada produto",
            List.of("stock:manage"),
            EnumSet.noneOf(ReportFilterKind.class),
            List.of(
                    text("Produto"),
                    text("Categoria"),
                    text("Unidade"),
                    quantity("Saldo"),
                    text("Medida"),
                    quantity("Mínimo"),
                    money("Custo médio"),
                    sum("Valor", ReportColumnKind.MONEY),
                    date("Vence primeiro em")));

    private static final Map<ReportType, ReportQuery> ALL = Stream.of(
                    REVENUE,
                    CASH_FLOW,
                    PAYABLES,
                    RECEIVABLES,
                    PAYMENTS,
                    SERVICES_PERFORMED,
                    SERVICE_PROFIT,
                    PROFESSIONALS,
                    COMMISSIONS,
                    CLIENTS,
                    APPOINTMENTS,
                    CANCELLATIONS,
                    NO_SHOWS,
                    PACKAGES,
                    STOCK)
            .collect(Collectors.toMap(
                    ReportQuery::type, Function.identity(), (one, other) -> one,
                    () -> new EnumMap<>(ReportType.class)));

    private ReportQueries() {}

    /** Na ordem em que aparecem para escolha. */
    public static List<ReportQuery> all() {
        return List.copyOf(ALL.values());
    }

    public static ReportQuery of(ReportType type) {
        return ALL.get(type);
    }

    private static ReportQuery.Column sum(String label, ReportColumnKind kind) {
        return new ReportQuery.Column(label, kind, true, false);
    }

    private static ReportQuery.Column commission(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.MONEY, true, true);
    }

    private static ReportQuery.Column text(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.TEXT, false, false);
    }

    private static ReportQuery.Column date(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.DATE, false, false);
    }

    private static ReportQuery.Column dateTime(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.DATE_TIME, false, false);
    }

    private static ReportQuery.Column money(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.MONEY, false, false);
    }

    private static ReportQuery.Column quantity(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.QUANTITY, false, false);
    }

    private static ReportQuery.Column percent(String label) {
        return new ReportQuery.Column(label, ReportColumnKind.PERCENT, false, false);
    }
}
