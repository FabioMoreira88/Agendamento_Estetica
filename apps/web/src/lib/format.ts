import type { Address, ServiceCosts } from "@agendamento-estetica/api-client";

const DAY = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

export function formatDay(instant: string): string {
  return DAY.format(new Date(instant));
}

/** Data e hora de um instante, no fuso da unidade. */
export function formatInstant(instant: string, timeZone: string): string {
  return new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short", timeZone }).format(new Date(instant));
}

/** Data sem horário, como a de nascimento. Não passa por Date, que a mudaria de dia conforme o fuso. */
export function formatPlainDate(date: string): string {
  return date.split("-").reverse().join("/");
}

const MONEY = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

export function formatMoney(value: number): string {
  return MONEY.format(value);
}

/** Formatos que parseMoney entende, para o atributo pattern do campo. */
export const MONEY_PATTERN = "\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?|\\d+([.,]\\d{1,2})?";

/** Lê 1.234,56 e também 1234.56. Campo vazio volta indefinido. */
export function parseMoney(text: string): number | undefined {
  if (!text) return undefined;
  const thousands = /^\d{1,3}(\.\d{3})+(,|$)/.test(text);
  return Number((thousands ? text.replaceAll(".", "") : text).replace(",", "."));
}

/** Atributos de um campo de valor em reais. */
export const MONEY_INPUT = { inputMode: "decimal", pattern: MONEY_PATTERN, title: "Exemplo: 149,90", maxLength: 13 } as const;

/** Valor já salvo, do jeito que a pessoa digita. */
export function toMoneyInput(value: number | undefined): string {
  return value === undefined ? "" : value.toLocaleString("pt-BR", { minimumFractionDigits: 2 });
}

export function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours && `${hours} h`, (rest || !hours) && `${rest} min`].filter(Boolean).join(" ");
}

export function formatCommission({ commissionType, commissionValue }: ServiceCosts = {}): string {
  if (commissionValue === undefined) return "Sem comissão";
  return commissionType === "PERCENT" ? `${commissionValue.toLocaleString("pt-BR")}%` : formatMoney(commissionValue);
}

const LONG_DATE = new Intl.DateTimeFormat("pt-BR", {
  weekday: "long",
  day: "numeric",
  month: "long",
  year: "numeric",
  timeZone: "UTC",
});

/** Como "segunda-feira, 4 de janeiro de 2027". */
export function formatLongDate(date: string): string {
  return LONG_DATE.format(new Date(`${date}T00:00:00Z`));
}

const SHORT_DAY = new Intl.DateTimeFormat("pt-BR", { weekday: "short", day: "numeric", timeZone: "UTC" });
const MONTH = new Intl.DateTimeFormat("pt-BR", { month: "long", year: "numeric", timeZone: "UTC" });

/** Como "seg., 4". */
export function formatShortDay(date: string): string {
  return SHORT_DAY.format(new Date(`${date}T00:00:00Z`));
}

/** Como "janeiro de 2027". */
export function formatMonth(date: string): string {
  return MONTH.format(new Date(`${date}T00:00:00Z`));
}

/** Horário de uma data e hora já no fuso da unidade. */
export function formatTime(local: string): string {
  return local.slice(11, 16);
}

/** Data e hora já no fuso da unidade, como 2027-01-04T09:00. Também não passa por Date. */
export function formatLocalDateTime(local: string): string {
  const [date = "", time = ""] = local.split("T");
  return `${formatPlainDate(date)}, ${time.slice(0, 5)}`;
}

export function formatCpf(digits: string): string {
  return digits.replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, "$1.$2.$3-$4");
}

export function formatAddress(address: Address | undefined): string {
  if (!address) return "";
  const street = [address.street, address.number, address.complement].filter(Boolean).join(", ");
  const city = [address.city, address.state].filter(Boolean).join("/");
  return [street, address.district, city].filter(Boolean).join(" · ");
}
