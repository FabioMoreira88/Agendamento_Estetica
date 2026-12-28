import type { ReportColumn, ReportDescription } from "@agendamento-estetica/api-client";
import { formatLocalDateTime, formatMoney, formatPlainDate } from "@/lib/format";

export type ReportType = ReportDescription["type"];

/** Endereço de cada relatório no site. */
export const REPORT_PATHS: Record<ReportType, string> = {
  REVENUE: "faturamento",
  CASH_FLOW: "fluxo-de-caixa",
  PAYABLES: "contas-a-pagar",
  RECEIVABLES: "contas-a-receber",
  PAYMENTS: "pagamentos",
  SERVICES_PERFORMED: "servicos-realizados",
  SERVICE_PROFIT: "servicos-mais-rentaveis",
  PROFESSIONALS: "profissionais",
  COMMISSIONS: "comissoes",
  CLIENTS: "clientes",
  APPOINTMENTS: "agendamentos",
  CANCELLATIONS: "cancelamentos",
  NO_SHOWS: "faltas",
  PACKAGES: "pacotes",
  STOCK: "estoque",
};

/** As datas e horas já chegam no fuso da unidade. */
export function formatCell(value: unknown, kind: ReportColumn["kind"]): string {
  if (value === null || value === undefined) return "";
  switch (kind) {
    case "MONEY":
      return formatMoney(Number(value));
    case "QUANTITY":
      return Number(value).toLocaleString("pt-BR");
    case "PERCENT":
      return `${Number(value).toLocaleString("pt-BR")}%`;
    case "DATE":
      return formatPlainDate(String(value));
    case "DATE_TIME":
      return formatLocalDateTime(String(value));
    default:
      return String(value);
  }
}

export function isNumeric(kind: ReportColumn["kind"]): boolean {
  return kind === "MONEY" || kind === "QUANTITY" || kind === "PERCENT";
}

/** Nome que a API deu ao arquivo. */
export function fileName(disposition: string | null): string | undefined {
  const encoded = disposition?.match(/filename\*=UTF-8''([^;]+)/)?.[1];
  return encoded && decodeURIComponent(encoded);
}
