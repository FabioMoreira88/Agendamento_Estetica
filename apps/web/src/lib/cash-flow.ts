import { shiftMonth } from "@/lib/payable";

/** Primeiro e último dia do mês de uma data, no formato dos campos de data. */
export function monthPeriod(date: string): { from: string; to: string } {
  const month = date.slice(0, 7);
  return { from: `${month}-01`, to: addDays(`${shiftMonth(month, 1)}-01`, -1) };
}

/** Em UTC, para que o horário de verão não mude o dia. */
export function addDays(date: string, days: number): string {
  const day = new Date(`${date}T00:00:00Z`);
  day.setUTCDate(day.getUTCDate() + days);
  return day.toISOString().slice(0, 10);
}
