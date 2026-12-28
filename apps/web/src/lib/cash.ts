import { formatMoney } from "@/lib/format";

/** Diferença entre o contado e o esperado, que é positiva quando sobrou dinheiro. */
export function describeDifference(difference: number): string {
  if (difference === 0) return "Sem diferença";
  return difference > 0 ? `Sobraram ${formatMoney(difference)}` : `Faltaram ${formatMoney(-difference)}`;
}
