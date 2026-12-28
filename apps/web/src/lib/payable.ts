import { formatMonth } from "@/lib/format";

/** Meses que separam dois meses como 2027-01. Aceita também uma data. */
export function monthsBetween(from: string, to: string): number {
  const index = (month: string) => Number(month.slice(0, 4)) * 12 + Number(month.slice(5, 7));
  return index(to) - index(from);
}

/** O mês que fica a tantos meses de outro, como 2027-01. */
export function shiftMonth(month: string, months: number): string {
  const index = Number(month.slice(0, 4)) * 12 + Number(month.slice(5, 7)) - 1 + months;
  return `${String(Math.floor(index / 12)).padStart(4, "0")}-${String((index % 12) + 1).padStart(2, "0")}`;
}

/** Meses a que uma despesa pode pertencer, em volta do vencimento. O valor é a distância, que acompanha a data. */
export function referenceMonthOptions(dueOn: string, current: number): { value: string; label: string }[] {
  const distances = new Set([-3, -2, -1, 0, 1, 2, 3, current]);
  return [...distances]
    .sort((a, b) => a - b)
    .map((distance) => ({
      value: String(distance),
      label: formatMonth(`${shiftMonth(dueOn, distance)}-01`) + (distance === 0 ? " (mês do vencimento)" : ""),
    }));
}
