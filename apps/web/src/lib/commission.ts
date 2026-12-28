import type { Commission, CommissionRule } from "@agendamento-estetica/api-client";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { COMMISSION_SOURCE_LABELS, type CommissionType } from "@/lib/labels";

export function formatRate(type: CommissionType, value: number): string {
  return type === "PERCENT" ? `${value.toLocaleString("pt-BR")}%` : formatMoney(value);
}

/** Como "40% de R$ 150,00, regra da campanha Verão". */
export function describeCalculation({ type, value, base, source, campaign }: Commission): string {
  if (!source || !type || value === undefined) return `Preço de ${formatMoney(base)}, sem regra de comissão`;
  const rate = type === "PERCENT" ? `${formatRate(type, value)} de ${formatMoney(base)}` : `${formatMoney(value)} por atendimento`;
  const origin = source === "CAMPAIGN" ? `campanha ${campaign}` : `regra por ${COMMISSION_SOURCE_LABELS[source].toLowerCase()}`;
  return `${rate}, ${origin}`;
}

/** A quem uma regra se aplica, como "Ana, Limpeza de pele". */
export function describeTarget({ professional, service, category }: CommissionRule): string {
  const names = [professional?.name, service?.name, category && `categoria ${category.name}`].filter(Boolean);
  const target = names.join(", ") || "Todos os serviços";
  return target.charAt(0).toUpperCase() + target.slice(1);
}

export function describePeriod({ startsOn, endsOn }: NonNullable<CommissionRule["campaign"]>): string {
  return startsOn === endsOn
    ? `Só em ${formatPlainDate(startsOn)}`
    : `De ${formatPlainDate(startsOn)} a ${formatPlainDate(endsOn)}`;
}
