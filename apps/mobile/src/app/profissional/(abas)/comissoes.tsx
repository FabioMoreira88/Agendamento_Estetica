import type { Commission } from "@agendamento-estetica/api-client";
import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { Button } from "@/components/button";
import { Badge, Card, Row } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { More } from "@/components/more";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useProfessional } from "@/components/use-professional";
import { todayIn, type Tone } from "@/lib/booking";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { commissionsQuery, commissionSummaryQuery } from "@/lib/work";

const COMMISSION_STATUS: Record<Commission["status"], { label: string; tone: Tone }> = {
  PAYABLE: { label: "A receber", tone: "good" },
  WAITING_CLIENT: { label: "Aguardando o cliente pagar", tone: "waiting" },
  SETTLED: { label: "Paga", tone: "neutral" },
  NO_RULE: { label: "Sem regra", tone: "bad" },
};

export default function CommissionsScreen() {
  const router = useRouter();
  const { id, units } = useProfessional();
  const summary = useQuery(commissionSummaryQuery(todayIn(units[0]?.timeZone ?? "America/Sao_Paulo")));
  const commissions = useInfiniteQuery(commissionsQuery(id));
  return (
    <Screen
      top
      refreshing={summary.isRefetching || commissions.isRefetching}
      onRefresh={() => {
        summary.refetch();
        commissions.refetch();
      }}
    >
      <Hero art="money" title="Suas comissões" subtitle="O que você tem a receber" />
      <Loaded query={summary}>
        {(totals) => {
          const mine = totals.filter(({ professional }) => professional.id === id);
          return mine.length === 0 ? (
            <Text tone="muted">Nada a receber agora.</Text>
          ) : (
            mine.map(({ unit, payable, waiting }) => (
              <Card key={unit.id}>
                {mine.length > 1 && <Text variant="strong">{unit.name}</Text>}
                <Row strong label="A receber" value={formatMoney(payable)} />
                <Row label="Aguardando os clientes pagarem" value={formatMoney(waiting)} />
              </Card>
            ))
          );
        }}
      </Loaded>
      <Button variant="outline" onPress={() => router.push("/profissional/pagamentos")}>
        Ver comissões pagas
      </Button>
      <Text variant="heading">Por atendimento</Text>
      <Loaded query={commissions}>
        {({ pages }) => {
          const list = pages.flatMap(({ items }) => items);
          return list.length === 0 ? (
            <Text tone="muted">As comissões aparecem quando um atendimento é concluído.</Text>
          ) : (
            list.map(({ id: key, service, performedOn, status, base, amount }) => (
              <Card key={key}>
                <Badge tone={COMMISSION_STATUS[status].tone}>{COMMISSION_STATUS[status].label}</Badge>
                <Row strong label={service} value={formatMoney(amount)} />
                <Text variant="small" tone="muted">
                  {`${formatPlainDate(performedOn)}, sobre ${formatMoney(base)}`}
                </Text>
              </Card>
            ))
          );
        }}
      </Loaded>
      <More query={commissions} />
    </Screen>
  );
}
