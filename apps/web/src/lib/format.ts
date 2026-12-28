import type { Address } from "@agendamento-estetica/api-client";

const DAY = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

export function formatDay(instant: string): string {
  return DAY.format(new Date(instant));
}

/** Data sem horário, como a de nascimento. Não passa por Date, que a mudaria de dia conforme o fuso. */
export function formatPlainDate(date: string): string {
  return date.split("-").reverse().join("/");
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
