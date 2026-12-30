import { UNIT_COLORS, type AuditLogResponse, type UnitColor } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { formatDuration, formatLocalDateTime, formatMoney, formatMonth, formatPlainDate } from "@/lib/format";
import {
  BOND_LABELS,
  COMMISSION_LABELS,
  COMMISSION_SOURCE_LABELS,
  CONSENT_LABELS,
  DAY_LABELS,
  EXPENSE_KIND_LABELS,
  FIELD_LABELS,
  MEASURE_LABELS,
  PAYMENT_METHOD_LABELS,
  ROLE_LABELS,
  STATUS_LABELS,
  TIME_ZONES,
  type AppointmentStatus,
  type Bond,
  type CommissionSource,
  type CommissionType,
  type ConsentType,
  type Day,
  type ExpenseKind,
  type MeasureUnit,
  type PaymentMethod,
  type RoleCode,
} from "@/lib/labels";
import { NOTIFICATION_LABELS, type NotificationType } from "@/lib/notifications";

const EMPTY = "vazio";
const MONEY_FIELDS = new Set(["price", "estimatedCost", "discount", "total", "amount", "openingAmount", "countedAmount", "expectedAmount", "difference", "credit", "cost", "goalRevenue"]);

type Names = { units: Map<string, string>; permissions: Map<string, string> };

/** Uma linha por campo alterado. Dados pessoais aparecem só pelo nome do campo, porque a API não guarda os valores. */
export function describeChanges(log: AuditLogResponse, names: Names): string[] {
  return Object.entries(log.changes).flatMap(([field, change]) => {
    const label = field in ROLE_LABELS ? ROLE_LABELS[field as RoleCode] : (FIELD_LABELS[field] ?? field);
    const { before, after } = change as { before?: unknown; after?: unknown };
    if (before === undefined && after === undefined) return [label];
    const next = formatValue(field, after, names);
    // Sem valor anterior, basta o novo. Em um cadastro, a lista anterior vem vazia em vez de ausente.
    if (before === undefined || log.action.endsWith(".created")) return next === EMPTY ? [] : [`${label}: ${next}`];
    return [`${label}: de ${formatValue(field, before, names)} para ${next}`];
  });
}

function formatValue(field: string, value: unknown, names: Names): string {
  if (value === undefined || value === null) return EMPTY;
  if (typeof value === "boolean") return value ? "sim" : "não";
  if (field === "schedule" && Array.isArray(value)) return value.map(formatPeriod).join(", ") || EMPTY;
  if (field === "cardRates" && Array.isArray(value)) return value.map(formatCardRate).join("; ") || EMPTY;
  if (field === "startsAt" || field === "endsAt") return formatLocalDateTime(String(value));
  if (field === "disabledTypes" && Array.isArray(value)) {
    return value.map((type) => NOTIFICATION_LABELS[type as NotificationType] ?? String(type)).join(", ") || EMPTY;
  }
  if (Array.isArray(value)) {
    return value.map((item) => formatItem(item, names)).join(", ") || EMPTY;
  }
  if (typeof value === "object") {
    return Object.values(value).filter(Boolean).join(", ") || EMPTY;
  }
  if (field === "consentType") return CONSENT_LABELS[value as ConsentType] ?? String(value);
  if (field === "appointmentStatus") return STATUS_LABELS[value as AppointmentStatus] ?? String(value);
  if (field === "commissionType") return COMMISSION_LABELS[value as CommissionType] ?? String(value);
  if (field === "commissionSource") return COMMISSION_SOURCE_LABELS[value as CommissionSource] ?? String(value);
  if (field === "bond") return BOND_LABELS[value as Bond] ?? String(value);
  if (["startsOn", "endsOn", "dueOn", "asOf", "expiresOn"].includes(field)) return formatPlainDate(String(value));
  if (field === "referenceMonth" || field === "goalMonth") return formatMonth(`${String(value)}-01`);
  if (field === "measure") return MEASURE_LABELS[value as MeasureUnit] ?? String(value);
  if (field === "expenseKind") return EXPENSE_KIND_LABELS[value as ExpenseKind] ?? String(value);
  if (field === "paymentMethod") return PAYMENT_METHOD_LABELS[value as PaymentMethod] ?? String(value);
  if (MONEY_FIELDS.has(field)) return formatMoney(Number(value));
  if (field === "durationMinutes" || field === "bufferMinutes") return formatDuration(Number(value));
  if (typeof value === "number") return value.toLocaleString("pt-BR");
  if (field === "format") return value === "XLSX" ? "Excel" : String(value);
  if (field === "phone") return maskPhone(String(value));
  if (field === "color") return UNIT_COLORS[value as UnitColor]?.label ?? String(value);
  if (field === "timeZone") return TIME_ZONES[String(value)] ?? String(value);
  return String(value);
}

/** Chega como "MONDAY 09:00-12:00". */
function formatPeriod(period: string): string {
  const [day = "", time = ""] = period.split(" ");
  return `${DAY_LABELS[day as Day] ?? day} ${time.replace("-", " às ")}`;
}

/** Chega como "CREDIT_CARD 3 4.99 30": forma, parcelas, taxa e dias. */
function formatCardRate(rate: string): string {
  const [method = "", installments = "1", percent = "0", days = "0"] = rate.split(" ");
  const label = PAYMENT_METHOD_LABELS[method as PaymentMethod] ?? method;
  return `${label}${installments === "1" ? "" : ` em ${installments}x`} ${Number(percent).toLocaleString("pt-BR")}% em ${days} dias`;
}

function formatItem(item: unknown, names: Names): string {
  if (typeof item !== "object" || item === null) return names.permissions.get(String(item)) ?? String(item);
  const { role, unitId } = item as { role: RoleCode; unitId?: string };
  const place = unitId ? (names.units.get(unitId) ?? "outra unidade") : "todas as unidades";
  return `${ROLE_LABELS[role]} (${place})`;
}

/** Início do dia escolhido, no fuso de quem consulta. O fim é o início do dia seguinte. */
export function dayBoundary(date: string, daysAhead = 0): string | undefined {
  const [year, month, day] = date.split("-").map(Number);
  if (!year || !month || !day) return undefined;
  return new Date(year, month - 1, day + daysAhead).toISOString();
}
