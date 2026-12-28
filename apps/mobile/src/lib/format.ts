import type { Address } from "@agendamento-estetica/api-client";

const MONEY = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const LONG = new Intl.DateTimeFormat("pt-BR", { weekday: "long", day: "numeric", month: "long", timeZone: "UTC" });
const WEEKDAY = new Intl.DateTimeFormat("pt-BR", { weekday: "short", timeZone: "UTC" });
const MONTH = new Intl.DateTimeFormat("pt-BR", { month: "short", timeZone: "UTC" });

export const formatMoney = (value: number) => MONEY.format(value);

export function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours && `${hours} h`, (rest || !hours) && `${rest} min`].filter(Boolean).join(" ");
}

/** A API manda datas e horas já no fuso da unidade. O dia é lido em UTC para o aparelho não o mudar. */
const plainDay = (local: string) => new Date(`${local.slice(0, 10)}T00:00:00Z`);

/** Como "segunda-feira, 4 de janeiro". */
export const formatDay = (local: string) => LONG.format(plainDay(local));

/** Como "10:30". */
export const formatTime = (local: string) => local.slice(11, 16);

/** Como "4 de janeiro, às 10:30", com o dia da semana. */
export const formatMoment = (local: string) => `${formatDay(local)}, às ${formatTime(local)}`;

/** Para começar uma linha ou um título com a data. */
export const capitalize = (text: string) => text.charAt(0).toUpperCase() + text.slice(1);

/** Como "04/01/2027". */
export const formatPlainDate = (date: string) => date.slice(0, 10).split("-").reverse().join("/");

export const formatInstantDay = (instant: string, timeZone: string) =>
  new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeZone }).format(new Date(instant));

export function dayParts(date: string) {
  const day = plainDay(date);
  return {
    weekday: WEEKDAY.format(day).replace(".", ""),
    day: String(day.getUTCDate()),
    month: MONTH.format(day).replace(".", ""),
  };
}

export function formatAddress({ street, number, complement, district, city, state }: Address): string {
  const place = [street, number, complement].filter(Boolean).join(", ");
  return [place, district, [city, state].filter(Boolean).join(" - ")].filter(Boolean).join(", ");
}
