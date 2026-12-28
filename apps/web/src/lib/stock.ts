import type { StockItem } from "@agendamento-estetica/api-client";
import { formatPlainDate } from "@/lib/format";
import type { MeasureUnit, StockAlert } from "@/lib/labels";

const SYMBOLS: Record<MeasureUnit, string> = { UNIT: "un", MILLILITER: "ml", GRAM: "g" };

/** Como "40,5 ml". */
export function formatQuantity(quantity: number, measure: MeasureUnit): string {
  return `${quantity.toLocaleString("pt-BR", { maximumFractionDigits: 3 })} ${SYMBOLS[measure]}`;
}

/** Atributos de um campo de quantidade. O ponto só separa milhares, porque 1.500 não pode virar 1,5. */
export const QUANTITY_INPUT = {
  inputMode: "decimal",
  pattern: "\\d{1,3}(\\.\\d{3})+(,\\d{1,3})?|\\d{1,9}(,\\d{1,3})?",
  title: "Exemplo: 1.500 ou 2,5",
  maxLength: 15,
} as const;

/** Lê o que o campo aceita. Campo vazio volta indefinido. */
export function parseQuantity(text: string): number | undefined {
  return text ? Number(text.replaceAll(".", "").replace(",", ".")) : undefined;
}

export function toQuantityInput(quantity: number | undefined): string {
  return quantity?.toLocaleString("pt-BR", { maximumFractionDigits: 3 }) ?? "";
}

/** Um saldo negativo também está abaixo do mínimo, então basta o primeiro aviso. */
export function mainAlerts(alerts: StockAlert[]): StockAlert[] {
  return alerts.includes("NEGATIVE") ? alerts.filter((alert) => alert !== "BELOW_MINIMUM") : alerts;
}

export function describeLot({ code, expiresOn }: { code?: string; expiresOn: string }): string {
  return `${code ? `Lote ${code}, validade` : "Validade"} ${formatPlainDate(expiresOn)}`;
}

/** Partes do saldo que são contadas ou retiradas em separado: cada lote e o que não tem validade informada. */
export function stockParts(item: StockItem): { lotId?: string; label: string; quantity: number }[] {
  const lots = item.lots.map((lot) => ({ lotId: lot.id, label: describeLot(lot), quantity: lot.quantity }));
  if (lots.length > 0 && item.withoutLot === 0) return lots;
  return [...lots, { label: lots.length > 0 ? "Sem validade informada" : "Saldo", quantity: item.withoutLot }];
}

export const QUANTITY_LABELS: Record<MeasureUnit, string> = {
  UNIT: "Quantidade",
  MILLILITER: "Quantidade, em ml",
  GRAM: "Quantidade, em gramas",
};
