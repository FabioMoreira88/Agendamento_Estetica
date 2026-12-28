import { useInfiniteQuery } from "@tanstack/react-query";
import { Badge, Card, Row } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { More } from "@/components/more";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useProfessional } from "@/components/use-professional";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { payoutsQuery } from "@/lib/work";

export default function PayoutsScreen() {
  const payouts = useInfiniteQuery(payoutsQuery(useProfessional().id));
  return (
    <Screen onRefresh={() => payouts.refetch()} refreshing={payouts.isRefetching}>
      <Loaded query={payouts}>
        {({ pages }) => {
          const list = pages.flatMap(({ items }) => items);
          return list.length === 0 ? (
            <Text tone="muted">Nenhum pagamento de comissão até agora.</Text>
          ) : (
            list.map(({ id, unit, paidOn, until, amount, items, reversedAt }) => (
              <Card key={id}>
                {reversedAt && <Badge tone="bad">Desfeito</Badge>}
                <Row strong label={`Pago em ${formatPlainDate(paidOn)}`} value={formatMoney(amount)} />
                <Text variant="small" tone="muted">
                  {`${items} ${items === 1 ? "atendimento" : "atendimentos"} até ${formatPlainDate(until)}, ${unit.name}`}
                </Text>
              </Card>
            ))
          );
        }}
      </Loaded>
      <More query={payouts} />
    </Screen>
  );
}
